plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.d09081.cinemaos"
    compileSdk = 35

    defaultConfig {
        // New package id avoids collisions with earlier test APKs signed by temporary CI keys.
        applicationId = "com.d09081.cinemaos.tv"
        minSdk = 23
        targetSdk = 28
        versionCode = 2
        versionName = "0.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
