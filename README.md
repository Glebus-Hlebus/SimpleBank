# SimpleBank — אפליקציית בנק דיגיטלי לצעירים (פרויקט גמר)

אפליקציית אנדרואיד (Java, Views + XML, Material 3, ממשק עברית מימין לשמאל). כל משתמש מקבל חשבון בנק וירטואלי בענן (Firebase), יכול להעביר כסף למשתמשים אחרים, לקחת הלוואה ולהחזיר אותה, לבדוק שערי מטבע ולשאול עוזר פיננסי מבוסס בינה מלאכותית.

התכנון המלא נמצא בספר הפרויקט (`04-Project-Book`): טבלת תכולות, מסכים, מחלקות ובסיס נתונים. ספר הפרויקט (docx ו־PDF) נמצא בתיקייה [docs/](docs/).

## מה האפליקציה עושה
| מסך | מה עושים בו |
|---|---|
| **LoginActivity** | מסך הפתיחה: כניסה עם אימייל וסיסמה (Firebase Authentication). משתמש שכבר מחובר עובר ישר למסך הראשי |
| **RegisterActivity** | הרשמה: `AuthService.register` יוצר משתמש, ואז `FirestoreService.saveUser` שומר ב־WriteBatch אחד את `users/{uid}` ואת `accounts/{uid}` עם יתרה 0 וחוב 0 |
| **HomeActivity** | יתרה וחוב בזמן אמת (`addSnapshotListener`), כפתורים לכל המסכים, 5 הפעולות האחרונות (RecyclerView), תפריט: פרופיל / התנתקות |
| **TransferActivity** | העברה לפי אימייל, סכום והערה. דו־שיח אישור (AlertDialog), ואז טרנזקציה של Firestore: קריאת שני החשבונות, בדיקת יתרה, עדכון שניהם ושתי רשומות פעולה |
| **LoanActivity** | לקיחת הלוואה (יתרה וחוב גדלים) והחזר. בחירת תאריך ושעה (DatePicker + TimePicker) לתזכורת: `AlarmManager` + `ReminderReceiver` + התראה. הרשאת `POST_NOTIFICATIONS` נשאלת בזמן ריצה |
| **HistoryActivity** | כל הפעולות מהחדש לישן, סינון ב־Spinner: הכל / כסף שנכנס / כסף שיצא / הלוואות |
| **CurrencyActivity** | שערי מטבע מהאינטרנט (Frankfurter API, `Thread` + `HttpURLConnection` + JSON) והמרה בזמן ההקלדה. העותק האחרון נשמר ב־SharedPreferences לשימוש בלי רשת |
| **AssistantActivity** | שאלה חופשית ל־Gemini API, יחד עם 30 הפעולות האחרונות של המשתמש |
| **ProfileActivity** | עריכת שם מלא, הצגת אימייל, מתג תזכורות (SharedPreferences), התנתקות |

הסכומים הם מספרים שלמים של שקלים (`long`).

## מבנה הקוד (`com.example.simplebank`, 18 קבצים ב־3 חבילות)
| חבילה | קובץ | תפקיד |
|---|---|---|
| שורש | `LoginActivity`, `RegisterActivity`, `HomeActivity`, `TransferActivity`, `LoanActivity`, `HistoryActivity`, `CurrencyActivity`, `AssistantActivity`, `ProfileActivity` | המסכים. ב־`onCreate`: `setContentView` + `initViews()` + `setupListeners()` |
| שורש | `TransactionAdapter` | ה־Adapter של רשימת הפעולות (RecyclerView) במסך הראשי ובהיסטוריה |
| שורש | `ReminderReceiver` | BroadcastReceiver שמציג את התראת התזכורת |
| `model` | `User`, `Transaction` | מחלקות נתונים עם בנאי ריק ו־get/set (בשביל `toObject` של Firestore) |
| `services` | `AuthService`, `FirestoreService` | שירותי **Singleton** (בנאי פרטי ו־`getInstance()`): כניסה, הרשמה, התנתקות, ושמירה וקריאה של המשתמש |
| `services` | `AuthCallback`, `SaveCallback`, `UserCallback` | ממשקי **Callback** (`onSuccess` / `onError`) שמחזירים את תשובת Firebase למסך |

העברת כסף והלוואה (`TransferActivity`, `LoanActivity`) משתמשות ב־`runTransaction` של Firestore ישירות, בכוונה: הכסף חייב טרנזקציה אטומית.

כל קובץ Java שנכתב בעזרת כלי בינה מלאכותית מסומן בהערה: `Written with the help of an AI tool (Claude, Anthropic)` (נדרש לפי הנחיות משרד החינוך, ראו ביבליוגרפיה [AI-1] בספר הפרויקט).

## בסיס הנתונים (Cloud Firestore)
| מסמך | שדות |
|---|---|
| `users/{uid}` | `uid`, `fullName`, `email` (באותיות קטנות, לחיפוש) |
| `accounts/{uid}` | `balance`, `debt` |
| `accounts/{uid}/transactions/{id}` | `type` (TRANSFER_IN / TRANSFER_OUT / LOAN / REPAY), `amount`, `counterpartEmail`, `note`, `timestamp` |

כללי האבטחה נמצאים ב־[SETUP-FIREBASE.md](SETUP-FIREBASE.md) (סעיף 5).

## הרצה
1. פתחו ב־Android Studio: File → Open → תיקיית הפרויקט.
2. **Firebase:** הקובץ `app/google-services.json` כבר בפרויקט (פרויקט Firebase בשם SimpleBank). בלי הקובץ מסך הכניסה מציג "Firebase עדיין לא מחובר".
3. **העוזר הפיננסי (Gemini, לא חובה):** קבלו מפתח חינמי ב־https://aistudio.google.com/apikey והוסיפו לקובץ `local.properties` (לא עולה ל־Git) את השורה `gemini.api.key=המפתח_שלכם`, ואז Build → Rebuild Project. בלי מפתח מסך העוזר מציג הודעה.
4. Run על אמולטור או טלפון עם אינטרנט.

## מגבלות ידועות
- התזכורת לא מדויקת לדקה (`setAndAllowWhileIdle`) ולא שורדת הפעלה מחדש של הטלפון.
- ההיסטוריה טוענת עד 200 פעולות אחרונות, והסינון נעשה באפליקציה.
- כללי האבטחה הם פישוט לפרויקט לימודי: בבנק אמיתי רק השרת מזיז כסף.

## גרסאות
Android Gradle Plugin 9.5.3, Gradle 9.9.4, Firebase BoM 35.3.0 (`firebase-auth`, `firebase-firestore`), תוסף `com.google.gms.google-services` 4.6.0, Material 1.14.0, AppCompat 1.8.0. הגרסאות מוגדרות ב־`gradle/libs.versions.toml`.
