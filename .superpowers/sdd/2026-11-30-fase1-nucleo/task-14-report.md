# Tarea 14 - informe
Commit db3fad2 "Bienvenida, permisos y aviso de teléfono no compatible".

## Implementado
LiveWallpaper (isSupported/isActive/chooserIntent); OnboardingViewModel (PermRow, PermsUi, refresh, finish que guarda onboardingDone y luego navega); WelcomeScreen (+WelcomeRoute con giro cada 2,75 s, transición 0,9 s, tabla SL, sombra de tarjeta), PermsScreen (+PermsContent sin estado), StartScreen, IncompatibleScreen; OnboardingParts.kt (ayudas comunes, archivo extra); PaperCliffRoot (rutas, Incompatible como inicio y sin salida salvo cerrar la app); POST_NOTIFICATIONS; textos en strings.xml; imágenes 1050/1022/1043/1055/1041 y 1036 (miniatura de «Con mis fotos») en drawable-nodpi; ScreenshotRule.kt (`compose.matches(name){}`); SmokeTest @Before.
## Pruebas
Onboarding: 11/11. Suite JVM completa verde (0 fallos). Ratios (máx 0,04): bienvenida claro/oscuro 0,0124/0,0124; permisos 0,0275/0,0276; primer-paso 0,0088/0,0086.
## TDD
RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.onboarding.*"` -> no compila (Unresolved reference OnboardingViewModel/WelcomeScreen/...). GREEN: mismo comando, 11 superadas.
## Interpretaciones / notas
- `matches` es extensión de ComposeContentTestRule (`compose.matches(...)`); captura con captureToImage + ImageIO, porque captureRoboImage no escribe nada fuera de los modos record/verify de Roborazzi. Tema por sufijo `-oscuro`; añade 36 dp de barra de estado.
- Robolectric no aplica `lineHeight = 1.em` por debajo de la altura natural de la primera línea (ni con Trim.Both). OnbTitle fuerza la caja a líneas×40 dp y centra el texto; en dispositivo, si Compose sí lo aplica, el desplazamiento es 0.
- Trim.None en todos los textos (CSS reparte el interlineado también en primera/última línea).
- «Con mis fotos»: replaceAll(Home) y luego go(Create()), para que atrás en Crear vuelva a Inicio.
- «Continuar» deshabilitado (no abre el diálogo como el prototipo).
- Botones de permiso: área táctil 48 dp con botón visual de 40.
- Si el usuario deniega fotos de forma permanente el botón no lleva a Ajustes (no pedido).
- ImageIO imprime «Tiff header had invalid endian marker» al leer las capturas de referencia (inocuo).
- Sin ToastState. Sin sombra... (sí hay sombra, con BlurMaskFilter).

## Ronda de arreglos 1 (commit 5d04812)
- I1: PermsScreen guarda `blocked` (clave); tras el resultado del lanzador, si nada concedido y `shouldShowRequestPermissionRationale` es false, la fila muestra «Actívalo en los ajustes del teléfono.» y el botón «Abrir ajustes» (ACTION_APPLICATION_DETAILS_SETTINGS). Vale para fotos y notificaciones. ON_RESUME ya re-comprueba. `PermsContent(..., blocked = emptySet())`: las capturas no cambian. Textos nuevos en strings.xml.
- I2: OnbTitle usa `40.sp.roundToPx()`.
- I3: Welcome entera (BoxWithConstraints + verticalScroll + heightIn(min = alto), el hueco con weight en la misma columna) y el contenido de Start se desplazan; «Empezar» sigue en el borde inferior a 892 dp.
- Sin prueba nueva para I1/I3 (JVM); cobertura: las 11 de onboarding + SmokeTest + suite JVM completa.
- Comando: `./gradlew :app:testDebugUnitTest --offline` -> BUILD SUCCESSFUL, 136 pruebas, 0 fallos.
- Ratios: bienvenida 0,0124/0,0124; permisos 0,0275/0,0276; primer-paso 0,0088/0,0086 (iguales que antes).
