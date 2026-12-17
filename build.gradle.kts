// Top-level build file
plugins {
    alias(libs.plugins.android.application) apply false
    // Declared here, applied in app/build.gradle.kts only when google-services.json exists
    alias(libs.plugins.google.services) apply false
}
