plugins {
    // Standard Android/Kotlin plugins
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)

    // Kotlin Annotation Processor (for Room database)
    id("kotlin-kapt")

    // Compose plugin
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.autonotify"
    compileSdk = 36 // Recommended compile SDK

    defaultConfig {
        applicationId = "com.example.autonotify"
        minSdk = 26 // Minimum SDK to support Background Location (Q is 29, but GMS requires 26+)
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Configuration to support modern Kotlin features
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }

    // Enable Jetpack Compose
    buildFeatures {
        compose = true
    }
}

dependencies {
    // ----------------------------------------------------
    // Core Android & Compose (Using your libs Catalog)
    // ----------------------------------------------------
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3) // Using Material3 as per your original file

    // ----------------------------------------------------
    // Project Specific Dependencies (AutoNotify Logic)
    // ----------------------------------------------------

    // 💾 Room Database
    val room_version = "2.6.1"
    implementation("androidx.room:room-runtime:$room_version")
    kapt("androidx.room:room-compiler:$room_version")
    implementation("androidx.room:room-ktx:$room_version") // Coroutine support

    // 🗺 Geofencing / Location Services
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // 🕒 WorkManager (For reliable background SMS sending)
    implementation("androidx.work:work-runtime-ktx:2.9.0") // <-- ADJUSTED TO 2.9.0

    // 🔄 Coroutines (Essential for clean async operations with Room/WorkManager)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // 🧭 Compose Navigation (Best practice for multi-screen Compose apps)
    implementation("androidx.navigation:navigation-compose:2.7.5")

    // ----------------------------------------------------
    // Testing Dependencies
    // ----------------------------------------------------
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
