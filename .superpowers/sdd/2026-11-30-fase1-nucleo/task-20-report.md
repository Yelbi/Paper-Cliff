# Informe Tarea 20a

## Implementado
- `app/build.gradle.kts`: `signingConfigs.release` solo si existe `-Ppapercliff.keystoreProperties`. Lee `storeFile` (absoluto o relativo a la carpeta del archivo), `storePassword`, `keyAlias` y `keyPassword` con `java.util.Properties` (importado arriba: dentro de `android {}` `java` lo captura la extensión). Si falta el archivo o una clave, el error dice cuál.
- Sin la propiedad, un `gradle.taskGraph.whenReady` lanza «Falta papercliff.keystoreProperties» solo si el grafo contiene `assembleRelease`, `bundleRelease` o `packageRelease` de `:app`. La configuración no falla. `isMinifyEnabled` sigue en `false`.
- `docs/superpowers/fase1-verificacion.md`: instalación, datos de HyperOS y los 14 puntos sin marcar.

## Verificación
- Sin propiedad: `./gradlew :app:assembleRelease` -> `Falta papercliff.keystoreProperties`, BUILD FAILED. `:app:assembleDebug :app:testDebugUnitTest` -> BUILD SUCCESSFUL.
- Clave desechable (`mktemp -d`, `keytool ... -storepass -keypass -dname "CN=Prueba Desechable"`): `assembleRelease -Ppapercliff.keystoreProperties=<tmp>/firma.properties` -> BUILD SUCCESSFUL (1m 34s). `apksigner verify --print-certs`: `Signer #1 certificate DN: CN=Prueba Desechable`, SHA-256 `96e1604b...446d36`.
- Errores con la propiedad: sin `keyAlias` -> «Falta 'keyAlias' en <ruta>/firma.properties»; archivo inexistente -> «No existe el archivo de firma: <ruta>/nada.properties». (Esto falla también en debug, porque la propiedad se ha dado y es inválida: intencionado.)
- Limpieza: carpeta temporal y `app/build/outputs/apk/release/` borradas (comprobado).

## Paso 2
- `./gradlew :app:testDebugUnitTest --rerun-tasks`: BUILD SUCCESSFUL, 222 pruebas, 0 fallos.
- `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest`: BUILD SUCCESSFUL, 14 pruebas, 0 fallos (los XML de resultados suman 14; la tarea tardó 8 s, es posible que parte viniera de caché de Gradle).

## Archivos
`app/build.gradle.kts`, `docs/superpowers/fase1-verificacion.md`. Commit con el mensaje pedido (-F, UTF-8 comprobado con iconv). No se tocó `progress.md`, ni `~/.config/papercliff/`, ni el POCO.

## Autorrevisión / notas
- Cualquier tarea `assemble/bundle/packageRelease` falla sin propiedad; `testReleaseUnitTest`, `lintRelease` y similares no se bloquean (el brief no las pide).
- `git status` limpio antes y después; ninguna clave ni properties en el índice.
- El control de seguridad del entorno pidió justificar el `rm`; se hizo con la cita de la instrucción.
