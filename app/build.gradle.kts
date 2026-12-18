plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.incognitoblocker"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.incognitoblocker"
        minSdk = 26
        targetSdk = 35
        // Raise these two each time you change the app, so the phone sees it as an update.
        versionCode = 3
        versionName = "2.0"
    }

    signingConfigs {
        // A fixed key kept in the repo, so each new build installs over the old one
        // and Android keeps the accessibility and restricted-settings switches.
        // Keep the repo private.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

// No libraries beyond the Kotlin standard library, which the Kotlin plugin adds.
