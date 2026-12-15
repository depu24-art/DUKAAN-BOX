plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.dukaan.soundbox"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dukaan.soundbox"
        minSdk = 24
        targetSdk = 34
        // Har GitHub build ka number badhta hai, taaki nayi APK purane app ke upar bina data khoye install ho.
        val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toIntOrNull() ?: 1
        versionCode = build
        versionName = "1.$build"
    }

    // Ek fixed key, taaki naya version purane ke upar install ho sake.
    // Ye apni dukaan ke liye sideload app hai, Play Store ke liye nahi.
    signingConfigs {
        create("shop") {
            storeFile = file("../release.jks")
            storePassword = "soundbox123"
            keyAlias = "soundbox"
            keyPassword = "soundbox123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shop")
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
