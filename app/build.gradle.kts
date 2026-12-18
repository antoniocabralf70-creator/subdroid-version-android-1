plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.subdroid.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.subdroid.app"
        minSdk = 26
        // targetSdk 28: a partir do 29 o Android bloqueia exec() de binários dentro de
        // /data (W^X). O launcher executa o Box64 empacotado em nativeLibraryDir; ver docs/LIMITATIONS.md.
        targetSdk = 28
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    packaging { jniLibs { useLegacyPackaging = true } }
    buildTypes { release { isMinifyEnabled = false } }
    lint { abortOnError = false; checkReleaseBuilds = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core"))
    implementation(project(":compatibility"))
    implementation(project(":native"))
}
