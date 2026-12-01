### Task 1: Esqueleto del proyecto

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/mipmap-anydpi/ic_launcher.xml` (icono adaptable vectorial provisional)
- Create: `app/src/main/kotlin/com/papercliff/app/{PaperCliffApp.kt, MainActivity.kt, AppGraph.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/SmokeTest.kt`

**Interfaces:**
- Produces:
  - `class PaperCliffApp : Application { lateinit var graph: AppGraph }`.
  - `class AppGraph(val context: Context)` es el contenedor de dependencias a mano; las tareas siguientes le añaden propiedades `val … by lazy`.
  - `fun Context.graph(): AppGraph`.

- [ ] **Paso 1: escribir la prueba que falla.**

```kotlin
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun launches_showsAppName() { compose.onNodeWithText("Paper Cliff").assertExists() }
}
```

- [ ] **Paso 2: ejecutarla y ver que falla.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.SmokeTest"`
  - Expected: falla de compilación (no existe `MainActivity`). Antes hay que crear el proyecto:
    - El wrapper se genera con la distribución de Gradle 9.7.1 en caché: `~/.gradle/wrapper/dists/gradle-9.7.1-bin/*/gradle-9.7.1/bin/gradle wrapper --gradle-version 9.7.1`.
    - Los plugins de `:app` son `com.android.application`, `org.jetbrains.kotlin.plugin.compose`, `com.google.devtools.ksp`, `androidx.room` e `io.github.takahirom.roborazzi`.
    - Además: `buildFeatures.compose = true`, Java 17, `testOptions.unitTests.isIncludeAndroidResources = true` y `room { schemaDirectory("$projectDir/schemas") }`.
- [ ] **Paso 3: implementar `MainActivity` y `PaperCliffApp`.**
  - `MainActivity : ComponentActivity` llama a `enableEdgeToEdge()` y muestra `Text("Paper Cliff")`; las tareas siguientes la cambian.
  - El manifiesto declara el `uses-feature` de fondos animados de «Global Constraints» y el tema sin barra de título, con `windowBackground` `#F6F5F1` en claro y `#111215` en oscuro.
- [ ] **Paso 4: ejecutar la prueba y ver que pasa.**
  - Run: el comando del paso 2.
  - Expected: `BUILD SUCCESSFUL`, 1 prueba superada.
  - Además, `./gradlew :app:assembleDebug` termina con `BUILD SUCCESSFUL`.
- [ ] **Paso 5: commit.** `git add -A && git commit -m "Esqueleto de la app Paper Cliff"`

