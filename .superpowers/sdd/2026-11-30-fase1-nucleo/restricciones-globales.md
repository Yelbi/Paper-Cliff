## Global Constraints

- **SDK:** minSdk 29, targetSdk 36 y **compileSdk 37**. Las versiones de AndroidX del catálogo lo exigen (Fase 0, hallazgo 5). En esta laptop ya están instaladas `platforms;android-37.0` y `android-37.1`; en otra máquina se instalan con `sdkmanager`. Si alguna dependencia pide la 37.1, se fija la versión menor con la DSL de AGP 9 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`). namespace y applicationId provisional `com.papercliff.app`; versionCode 1, versionName "1.0".
- **Versiones exactas** en `gradle/libs.versions.toml`:

  | Paquete | Versión | Paquete | Versión |
  |---|---|---|---|
  | agp | 9.3.1 | room | 2.8.5 |
  | kotlin | 2.4.10 | datastore | 1.3.0 |
  | ksp | 2.3.14 | coil | 3.6.3 |
  | composeBom | 2026.11.01 | work | 2.12.0 |
  | activityCompose | 1.13.0 | junit | 4.13.2 |
  | lifecycle | 2.11.1 | robolectric | 4.18.1 |
  | coreKtx | 1.19.1 | roborazzi | 1.80.0 |
  | coroutines | 1.11.0 | androidxTestExtJunit | 1.3.0 |
  | uiautomator | 2.4.1 | | |

  Con AGP 9 **no** se aplica `org.jetbrains.kotlin.android` en `:app`, porque Kotlin ya viene integrado. En el `build.gradle.kts` raíz se declara `alias(libs.plugins.kotlin.android) apply false` para fijar Kotlin 2.4.10, como en `MikuAvatar`.
- **Textos:** interfaz en español. Todos los textos van en `app/src/main/res/values/strings.xml`, copiados literalmente del prototipo salvo los cambios de la §5 del diseño y los textos nuevos que da este plan.
- **Medidas:** 1 px CSS del prototipo = 1 dp. Los tamaños de letra pasan de px a sp. `letter-spacing` en em → `TextUnit` em. `line-height: 1` → `lineHeight = 1.em` con `LineHeightStyle(Center, Trim.Both)`.
- **Fuentes incluidas:**
  - Space Grotesk (OFL), pesos 300–700.
  - JetBrains Mono (OFL), 400 y 500.
  - Material Symbols Rounded (Apache 2.0) con opsz 24, wght 300 y GRAD 0, y FILL 0 o 1.
- **Galería completa:** acceso completo a la galería, como en el prototipo. `<uses-feature android:name="android.software.live_wallpaper" android:required="true"/>` y comprobación al abrir la app.
- **Permisos prohibidos:** nada de `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `ACCESS_BACKGROUND_LOCATION` ni servicio en primer plano permanente. Sin IA, sin Pexels, Unsplash ni Pixabay, y sin «Profundidad».
- **Filtros** (CSS exacto):

  | Nombre | CSS |
  |---|---|
  | Original | `none` |
  | Papel | `sepia(.22) saturate(.85) brightness(1.04) contrast(.96)` |
  | Mono | `grayscale(1) contrast(1.08)` |
  | Frío | `saturate(.9) hue-rotate(-12deg) brightness(1.03)` |
  | Cálido | `sepia(.3) saturate(1.25) hue-rotate(-8deg)` |
  | Noche | `brightness(.68) contrast(1.12) saturate(.75)` |
- **Ritmo y disparadores:**
  - Intervalos: 1, 5, 10, 15, 30, 60, 360 y 1440 min.
  - «Al desbloquear» solo cambia si pasó al menos 1 minuto desde el último cambio.
  - Transiciones: Fundido (1,1 s), Corte y Zoom suave (1,1 s; la entrante pasa de escala 1,08 a 1,0 mientras aparece).
- **Edición:** encuadre de 100 a 200 %; desenfoque de 0 a 24 px, con escala ×1,06 cuando hay desenfoque; atenuado de 0 a 60 %. El desenfoque en píxeles del dispositivo es `px × anchoSuperficie / 412`.
- **Batería baja:** umbrales de 10, 15, 20 o 30 %, con 20 % por defecto.
- **Carrusel nuevo por defecto:** cada 10 min, Aleatorio, Fundido, «Al desbloquear» y «Doble toque» activados, «Al conectar el cargador» desactivado, «Esperar a que se apague la pantalla» activado, destino «Uno distinto en cada una» (si el inicio aún no tiene carrusel, «Bloqueo e inicio»: ruling de la revisión final, Important 4).
- **Fuera de la Fase 1 (no aparecen):** videos, Explorar y «Galería», Horario, reglas, «Hoy» y ubicación. Las pestañas Explorar y Horario muestran «Explorar llega en una próxima versión.» y «Horario llega en una próxima versión.».
- **Git:** rama `fase1-nucleo`, un commit local por tarea con la identidad del repositorio. Push y merge solo con el visto bueno del usuario.
- **Comandos:** desde la raíz del repositorio, `./gradlew` en Git Bash (en PowerShell, `.\gradlew.bat`). Las pruebas instrumentadas necesitan el emulador con Android 16 encendido.
- **Resultados de la Fase 0, ya incorporados a este plan** (`docs/superpowers/fase0-resultados.md`, 30/11/2026):
  - El plan B con `setBitmap(…, FLAG_LOCK)` al recibir `SCREEN_OFF` funciona en el emulador y en el POCO. En HyperOS **es el único camino para el bloqueo**, porque aplica los fondos animados de terceros solo al inicio.
  - El doble toque llega por `onTouchEvent` y por `onCommand("android.wallpaper.tap")`.
  - `notifyColorsChanged()` con la pantalla apagada no da problemas.
  - **Cambio respecto al diseño original del plan:** «visible con el bloqueo activo» **no** sirve para saber si el motor está en el bloqueo (en HyperOS ocurre durante la animación de desbloqueo). Se usa `LockPlacement` (Tarea 11), que se basa en `getWallpaperFlags()` (API 34+) o en `WallpaperManager.getWallpaperId(FLAG_LOCK)`.
  - **Cambio:** el receptor de sucesos se registra con `RECEIVER_EXPORTED` (Tarea 12); con `NOT_EXPORTED` no llega `USER_PRESENT`.
  - Los coeficientes `k` y `p` ya están en la §8 de los resultados, medidos con el día de uso del 30/11. La Tarea 18 los copia de ahí.

