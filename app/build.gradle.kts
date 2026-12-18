
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.djoyo.laundry"
    compileSdk = 35

dependencies {
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}

    defaultConfig {
        applicationId = "id.djoyo.laundry"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Samakan target Java menjadi 17
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Samakan target Kotlin menjadi 17
    kotlinOptions {
        jvmTarget = "17"
    }
}
