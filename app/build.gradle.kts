plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing comes from environment variables (set as GitHub secrets in CI).
// Without them, the release build falls back to the debug key so it still installs.
val keystorePath: String? = System.getenv("SENTOSA_KEYSTORE")

android {
    namespace = "ro.sentosa.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ro.sentosa.app"
        minSdk = 26
        targetSdk = 37
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SENTOSA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SENTOSA_KEY_ALIAS")
                keyPassword = System.getenv("SENTOSA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // phones only (ARM); keeps the APK small. The emulator uses the debug build.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            signingConfig = if (keystorePath != null) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        // keep the AI model uncompressed so MediaPipe can memory-map it
        noCompress += "tflite"
        localeFilters += listOf("ro", "en")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.exifinterface)
    implementation(libs.mediapipe.tasks.vision)
    implementation(libs.tensorflow.lite)
    implementation(libs.youtube.player)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
