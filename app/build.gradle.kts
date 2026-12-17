import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// The Gemini API key is kept in local.properties (not uploaded to GitHub): gemini.api.key=...
// If it is missing, the assistant screen shows a message instead of calling the API.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val geminiApiKey: String = localProperties.getProperty("gemini.api.key", "").trim()
    .replace("\\", "\\\\").replace("\"", "\\\"")

// The Google Services plugin needs app/google-services.json (downloaded from the Firebase Console).
// Until the file is added, the project still builds; the app then shows "Firebase is not connected".
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.simplebank"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.simplebank"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)

    // Firebase BoM keeps all Firebase library versions compatible
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
}
