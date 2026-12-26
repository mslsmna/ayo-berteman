plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

// Kode yang dipakai kedua aplikasi: pembaruan otomatis.
android {
    namespace = "id.bersama"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    api(platform("androidx.compose:compose-bom:2024.12.01"))
    api("androidx.compose.runtime:runtime")
}
