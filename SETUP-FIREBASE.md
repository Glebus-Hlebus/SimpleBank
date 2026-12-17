# Подключение Firebase к SimpleBank (для ученика)

Проект уже собирается без Firebase. Чтобы регистрация реально работала, нужно создать проект в Firebase и положить в `app/` файл `google-services.json`. Пока файла нет, приложение запускается на экране входа (LoginActivity), кнопки отключены и показано сообщение «Firebase עדיין לא מחובר».

## 1. Создать проект Firebase
1. Откройте https://console.firebase.google.com и войдите аккаунтом Google.
2. Create a project (или Add project). Название: **SimpleBank** (то же, что имя проекта в Android Studio). Continue.
3. Google Analytics: выключите переключатель (сейчас не нужен). Continue, затем Create project.

## 2. Включить Authentication (Email/Password)
1. В левом меню: Build > Authentication > Get started.
2. Вкладка Sign-in method > Email/Password.
3. Включите первый переключатель (Enable). Email link включать не нужно. Save.

## 3. Создать Cloud Firestore
1. Build > Firestore Database > Create database.
2. Место сервера оставьте по умолчанию (например eur3). Next.
3. Выберите **Start in test mode**. Create.
   Тестовый режим разрешает чтение и запись 30 дней, этого хватает для первых проверок. Для нормальной работы приложения замените правила на предложенные в разделе «Правила безопасности» ниже.

## 4. Добавить Android-приложение и скачать файл
1. На странице Project Overview нажмите значок Android (Add app).
2. Android package name: **com.example.simplebank** (точно, буква в букву; он равен `applicationId` в `app/build.gradle.kts`).
3. Register app. Затем Download google-services.json.
4. В Android Studio переключите вид слева сверху с Android на **Project** и перетащите `google-services.json` прямо в папку `app/` (рядом с `app/build.gradle.kts`, не в корень проекта).
5. Нажмите **Sync Now**. Дальнейшие шаги мастера в консоли (добавление SDK) пропустите: зависимости и плагин уже прописаны в проекте.

Файл `google-services.json` подхватывается автоматически: в `app/build.gradle.kts` плагин `com.google.gms.google-services` применяется, только если файл существует.

## 5. Правила безопасности (Firestore > Rules)
Откройте Firestore Database > Rules, вставьте правила ниже и нажмите **Publish**.

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() { return request.auth != null; }
    function acc(id) { return /databases/$(database)/documents/accounts/$(id); }

    // Профиль: любой вошедший может найти получателя по email, менять можно только свой
    match /users/{uid} {
      allow read: if signedIn();
      allow create, update: if signedIn() && request.auth.uid == uid;
    }

    match /accounts/{uid} {
      // Транзакция перевода читает счёт получателя, поэтому чтение разрешено любому вошедшему
      allow read: if signedIn();

      // Новый счёт: только свой и только с нулями
      allow create: if signedIn() && request.auth.uid == uid
                    && request.resource.data.balance == 0
                    && request.resource.data.debt == 0;

      // Свой счёт: «баланс минус долг» не может вырасти от собственной записи.
      // Кредит (+X к балансу и +X к долгу), погашение (-X и -X) и отправка перевода (-X) проходят,
      // а «нарисовать» себе деньги нельзя.
      allow update: if signedIn() && request.auth.uid == uid
                    && request.resource.data.balance >= 0
                    && request.resource.data.debt >= 0
                    && request.resource.data.balance - request.resource.data.debt
                       <= resource.data.balance - resource.data.debt;

      // Чужой счёт (получатель перевода): меняется только balance, баланс только растёт,
      // и в ТОЙ ЖЕ транзакции счёт отправителя уменьшается ровно на эту сумму (getAfter)
      allow update: if signedIn() && request.auth.uid != uid
                    && request.resource.data.diff(resource.data).affectedKeys()
                         .hasOnly(['balance'])
                    && request.resource.data.balance > resource.data.balance
                    && getAfter(acc(request.auth.uid)).data.balance
                       == get(acc(request.auth.uid)).data.balance
                          - (request.resource.data.balance - resource.data.balance);

      // Операции: читает только владелец. В свою историю пишет владелец,
      // в чужую можно добавить только запись TRANSFER_IN (её создаёт отправитель перевода)
      match /transactions/{txId} {
        allow read: if signedIn() && request.auth.uid == uid;
        allow create: if signedIn() && request.resource.data.amount > 0
                      && (request.auth.uid == uid
                          || request.resource.data.type == 'TRANSFER_IN');
      }
    }
  }
}
```

Почему так: перевод одной Firestore-транзакцией меняет **два** документа `accounts` (свой и получателя) и создаёт две записи в `transactions`. Правило «каждый пишет только своё» не подходит, ведь отправителю нужно увеличить баланс получателя. Поэтому:
- чужой баланс можно только **увеличить**, и только если в той же транзакции твой баланс уменьшается **ровно на ту же сумму** (`getAfter` видит документ таким, каким он будет после транзакции);
- свой счёт нельзя «обогатить»: разница «баланс минус долг» от своей записи не растёт.

**Что осталось упрощением.** Кредит выдаётся без лимита на общий долг, а записи в истории проверяются частично (сумма > 0 и тип). В настоящем банке деньги двигает только сервер (Cloud Functions), а клиенту запрещено писать в `accounts`. Это стоит упомянуть в книге, в разделе «что я улучшил бы».

> Правила не проверены на живом Firebase (проекта ещё нет). Если после публикации правил перевод, кредит или регистрация дают «אין הרשאה לפעולה ב-Firestore», напиши мне: поправлю правило.

## 6. Ключ Gemini для «עוזר פיננסי» (необязательно)
1. Получите бесплатный ключ: https://aistudio.google.com/apikey
2. В файл `local.properties` в корне проекта (рядом с `settings.gradle.kts`, файл в `.gitignore`) добавьте строку `gemini.api.key=ВАШ_КЛЮЧ`.
3. Пересоберите проект (Build > Rebuild Project). Без ключа экран ассистента показывает понятное сообщение и не отправляет запросов. Ключ нельзя вставлять в код и коммитить в GitHub.

## 7. Проверка и запуск
- В Build нет красных ошибок после Sync.
- В Firebase Console включены и Email/Password, и Firestore, правила опубликованы.
- Запустите приложение на эмуляторе или телефоне с интернетом. Зарегистрируйте двух пользователей (на двух устройствах или по очереди), сделайте перевод с одного на другого по email и убедитесь, что у получателя баланс изменился сразу, без перезапуска.

## Контрольная точка для учителя
Выполните одну регистрацию и один перевод и покажите в Firebase Console:
- пользователь появился во вкладке **Authentication > Users** с его UID;
- документ появился в **Firestore Database > Data**: коллекция `users`, документ с тем же UID (поля `uid`, `fullName`, `email`);

Здесь же должны появиться документ `accounts/{uid}` (поля `balance` = 0, `debt` = 0) и после первой операции подколлекция `accounts/{uid}/transactions` (поля `type`, `amount`, `counterpartEmail`, `note`, `timestamp`).

## Частые ошибки
| Ошибка | Что делать |
|---|---|
| Кнопки входа отключены, сообщение «Firebase עדיין לא מחובר» | Файл лежит не в `app/`. Перенесите его (вид Project) и нажмите Sync Now |
| `No matching client found for package name` | Имя пакета в Firebase не совпадает с `applicationId`. Добавьте приложение заново с точным именем и скачайте новый файл |
| `PERMISSION_DENIED` в Firestore | Правила не опубликованы или прошло 30 дней тестового режима. Вставьте правила из раздела 5 и нажмите Publish |
| Поиск получателя ничего не находит | Получатель должен быть зарегистрирован в этой версии приложения (email хранится в нижнем регистре в `users`) |
| `The given password is invalid` | Пароль короче 6 символов |
| `does not define a no-argument constructor` | В `User` нет пустого публичного конструктора (в этом проекте он есть) |
| `A network error has occurred` | Нет интернета на эмуляторе или телефоне. Проверьте Wi-Fi, в эмуляторе Device Manager > Cold Boot Now |
| Повторная регистрация с тем же email | Ожидаемая ошибка «כתובת האימייל כבר רשומה»: Firebase не создаёт двух пользователей с одной почтой |
