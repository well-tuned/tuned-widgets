plugins {
    id("com.android.application")
}

android {
    namespace = "com.tarek.tunedwidgets"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tarek.tunedwidgets"
        minSdk = 26
        targetSdk = 35
        versionCode = 18
        versionName = "1.17.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Sign with debug key so the APK installs directly out of the box.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Pure Android SDK — zero external dependencies for a tiny, fast, rock-solid APK.
}
