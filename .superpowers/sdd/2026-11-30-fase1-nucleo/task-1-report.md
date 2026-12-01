# Informe Tarea 1: Esqueleto del proyecto

Commit: 94e4731 "Esqueleto de la app Paper Cliff" (rama fase1-nucleo).

## Implementado
Proyecto Gradle (settings, build raiz, gradle.properties, libs.versions.toml con TODAS las versiones de las restricciones globales, wrapper 9.7.1), `:app` con plugins android.application, kotlin.compose, ksp, androidx.room y roborazzi (sin kotlin.android), Java 17, compose, includeAndroidResources, `room { schemaDirectory }`. Manifiesto con uses-feature live_wallpaper, temas claro/oscuro (windowBackground #F6F5F1 / #111215), icono adaptable vectorial provisional, PaperCliffApp, AppGraph, `Context.graph()`, MainActivity (edge-to-edge + Text "Paper Cliff"), SmokeTest. local.properties creado (ignorado por git).

## TDD
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.SmokeTest"` -> `e: SmokeTest.kt:12:54 Unresolved reference 'MainActivity'`, BUILD FAILED (esperado).
- GREEN: mismo comando -> BUILD SUCCESSFUL. Luego `./gradlew test :app:assembleDebug` -> BUILD SUCCESSFUL, 1 prueba, 0 fallos.

## Cambios respecto a las restricciones
- compileSdk: con 37.0 AGP rechazo las AAR de compose 1.13.0 (piden 37.1); se uso `compileSdk { version = release(37) { minorApiLevel = 1 } }` (previsto en el encargo).
- Ninguna version del catalogo se cambio.
- SmokeTest usa `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` (la API sin v2 esta deprecada y daba warning). Nota: v2 usa StandardTestDispatcher.

## Auto-revision / concerns
- No se hizo `git add -A`: `.superpowers/` esta sin rastrear y no se commiteo (solo los archivos del proyecto). El controlador decide si lo ignora o lo versiona.
- Se anadieron colors.xml (+values-night) y values-night/themes.xml no listados en el brief, necesarios para claro/oscuro e icono.
- Git avisa de LF->CRLF (autocrlf), solo warnings.
- Ninguna dependencia de tareas futuras (Room, Coil, WorkManager, etc.) esta usada aun en codigo, pero resuelven y compilan; ksp(room-compiler) sin entidades no genera nada.
