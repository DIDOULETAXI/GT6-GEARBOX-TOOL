plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.gt6.flip"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.gt6.flip"
        minSdk = 23
        targetSdk = 35
        versionCode = 5
        versionName = "1.4-native-beta"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
