import java.util.Properties

plugins {
    // AGP 9 trae Kotlin integrado: no se aplica org.jetbrains.kotlin.android.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.papercliff.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.papercliff.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // La clave vive fuera del repositorio: -Ppapercliff.keystoreProperties=<ruta a firma.properties>.
    val firmaRuta = providers.gradleProperty("papercliff.keystoreProperties").orNull
    if (firmaRuta != null) {
        signingConfigs {
            create("release") {
                val archivo = file(firmaRuta)
                require(archivo.isFile) { "No existe el archivo de firma: $archivo" }
                val props = Properties().apply { archivo.inputStream().use { load(it) } }
                fun dato(clave: String) =
                    props.getProperty(clave)?.takeIf { it.isNotBlank() }
                        ?: error("Falta '$clave' en $archivo")
                storeFile = File(dato("storeFile")).let { if (it.isAbsolute) it else File(archivo.parentFile, it.path) }
                storePassword = dato("storePassword")
                keyAlias = dato("keyAlias")
                keyPassword = dato("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (firmaRuta != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.androidx.work.runtime.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}

// Sin la propiedad solo fallan las tareas que producen la versión release; debug y pruebas siguen.
gradle.taskGraph.whenReady {
    if (!providers.gradleProperty("papercliff.keystoreProperties").isPresent &&
        allTasks.any { it.project == project && it.name.matches(Regex("(assemble|bundle|package)Release")) }
    ) throw GradleException("Falta papercliff.keystoreProperties")
}
