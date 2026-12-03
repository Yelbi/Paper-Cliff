### Task 20: APK firmada y verificación en el POCO

**Files:**
- Modify: `app/build.gradle.kts`
  - Añade `signingConfigs.release`, que lee `storeFile`, `storePassword`, `keyAlias` y `keyPassword` de un archivo cuya ruta viene en la propiedad de Gradle `papercliff.keystoreProperties`. El archivo está **fuera** del repositorio, por ejemplo en `%USERPROFILE%\.config\papercliff\firma.properties`.
  - Si falta la propiedad, `assembleRelease` falla con el mensaje «Falta papercliff.keystoreProperties».
- Create: `docs/superpowers/fase1-verificacion.md`

**Interfaces:**
- Consumes: toda la Fase 1.

- [ ] **Paso 1: crear la clave de firma** fuera del repositorio.
  - Run: `keytool -genkeypair -v -keystore "$HOME/.config/papercliff/papercliff-release.jks" -alias papercliff -keyalg RSA -keysize 4096 -validity 36500`. Después se escribe `firma.properties` junto al `.jks`.
  - Se avisa al usuario de que guarde una copia del `.jks` y de las contraseñas: sin ellas no podrá actualizar la app instalada.
- [ ] **Paso 2: ejecutar todas las pruebas.**
  - Run: `./gradlew :app:testDebugUnitTest` y, con el emulador encendido, `./gradlew :app:connectedDebugAndroidTest`.
  - Expected: `BUILD SUCCESSFUL` en las dos, sin pruebas fallidas.
- [ ] **Paso 3: compilar la versión firmada.**
  - Run: `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`
  - Expected: `app/build/outputs/apk/release/app-release.apk`.
- [ ] **Paso 4: instalar en el POCO.**
  - Run: `adb install -r app/build/outputs/apk/release/app-release.apk`
  - Expected: `Success`.
- [ ] **Paso 5: verificación con el usuario.** Se marca cada punto en `docs/superpowers/fase1-verificacion.md`:
  1. Bienvenida → permisos → «Activar» abre el selector y, al volver, aparece «Listo».
  2. Crear un carrusel con «Cámara» entero, cada 1 min, «Uno distinto en cada una».
  3. El bloqueo y el inicio muestran carruseles distintos. El cambio ocurre al apagar la pantalla («Esperar» activado).
  4. Al desbloquear cambia el inicio con fundido (solo si pasó 1 min).
  5. El doble toque en un hueco del inicio cambia el fondo.
  6. El cargador cambia el fondo si el disparador está activo.
  7. La vista previa con filtro, desenfoque y atenuado queda igual como fondo.
  8. «Solo hasta el próximo cambio» vuelve al carrusel tras el siguiente cambio.
  9. Compartir una foto desde la galería abre la vista previa.
  10. Ajustes: el umbral de batería, el modo de bloqueo, el tema y los créditos funcionan.
  11. Widget y mosaico.
  12. Borrar una foto del carrusel desde la galería: el carrusel sigue sin pantallas negras (Review Focus 1).
  13. Poner otro fondo: llega el aviso (Review Focus 5).
  14. El icono provisional, para revisarlo con el usuario.
- [ ] **Paso 6: commit.** `git add app/build.gradle.kts docs/superpowers/fase1-verificacion.md && git commit -m "Fase 1: versión firmada y verificación en el POCO"`
