plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Nomor versi naik sendiri tiap kali GitHub membangun aplikasi.
val nomorVersi = (System.getenv("NOMOR_VERSI") ?: "1").toInt()
val berkasKunci = System.getenv("KUNCI_BERKAS")

android {
    namespace = "id.ayoberteman"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.ayoberteman"
        minSdk = 26
        targetSdk = 35
        versionCode = nomorVersi
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionName = "1.$nomorVersi"
        // Alamat repo tempat aplikasi mencari versi baru, diisi otomatis oleh GitHub.
        buildConfigField("String", "SALURAN", "\"ayo-berteman\"")
        buildConfigField("String", "REPO", "\"${System.getenv("GITHUB_REPOSITORY") ?: ""}\"")
    }
    signingConfigs {
        if (berkasKunci != null) create("rilis") {
            storeFile = file(berkasKunci)
            storePassword = System.getenv("KUNCI_SANDI")
            keyAlias = "ayoberteman"
            keyPassword = System.getenv("KUNCI_SANDI")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("rilis")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Rekaman dibaca langsung dari dalam APK, jadi tidak boleh dikompres.
    androidResources { noCompress += listOf("mp3", "webp") }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")

    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
