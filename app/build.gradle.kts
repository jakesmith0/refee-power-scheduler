plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.jakesmith0.refeepowerscheduler"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.jakesmith0.refeepowerscheduler"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "0.1.0-alpha1"
    }

    signingConfigs {
        val releaseStore = System.getenv("REFEE_ANDROID_KEYSTORE_FILE")
        if (!releaseStore.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = System.getenv("REFEE_ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("REFEE_ANDROID_KEY_ALIAS") ?: "release"
                keyPassword = System.getenv("REFEE_ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true }

    lint {
        // API 34 is intentional for the initial signage validation baseline.
        disable += "OldTargetApi"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
