plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "tech.minaverse.uangku"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "tech.minaverse.uangku"
        minSdk = 34
        targetSdk = 37
        versionCode = 17
        // Stable variant: ARM devices only, drop x86/x86_64
        // emulator native libs (ML Kit) to shrink the APK.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        resConfigs("id", "en")
        versionName = "1.4.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("debug")
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // Stable applicationId.
            applicationIdSuffix = ""
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Bundled (offline) ML Kit text recognition for receipt scanning.
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
}
