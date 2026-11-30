plugins {
    alias(libs.plugins.android.application) apply false
    // Fija Kotlin 2.4.10 (AGP 9 lo trae integrado; no se aplica en :app).
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.roborazzi) apply false
}
