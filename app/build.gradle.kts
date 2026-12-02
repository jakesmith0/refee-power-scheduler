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

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
