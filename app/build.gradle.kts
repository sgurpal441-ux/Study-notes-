plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gurpal.studynotes"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.gurpal.studynotes"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // On-device text recognition (OCR), works offline
    implementation("com.google.mlkit:text-recognition:16.0.0")
}
