plugins {
    // AGP 9 trae Kotlin integrado: no se aplica org.jetbrains.kotlin.android.
    id("com.android.application")
}

android {
    namespace = "com.papercliff.sonda"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.papercliff.sonda"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Solo por FileProvider, para exportar el registro.
    implementation("androidx.core:core:1.17.0")
}
