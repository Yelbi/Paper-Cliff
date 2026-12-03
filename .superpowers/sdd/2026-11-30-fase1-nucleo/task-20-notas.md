# Tarea 20: notas del controlador

Completan el brief (`task-20-brief.md`) y son tan obligatorias como él.

**Ruling del controlador: la Tarea 20 se parte en dos.**
- **20a, ahora, con un implementador:**
  - la configuración de firma en `app/build.gradle.kts`;
  - `docs/superpowers/fase1-verificacion.md` con los 14 puntos sin marcar;
  - el paso 2 (todas las pruebas).
  - La firma se comprueba con una clave de prueba desechable.
- **20b, después de la revisión final de la rama y con el usuario:**
  - crear la clave de verdad (paso 1);
  - compilar la versión firmada (paso 3);
  - instalarla en el POCO (paso 4);
  - la verificación (paso 5).
  - Crear una clave de firma y tocar el teléfono del usuario necesitan su visto bueno. Además, así la APK que prueba ya lleva los arreglos de la revisión final.

1. **La firma no puede romper la depuración ni las pruebas.**
   - Si falta `papercliff.keystoreProperties`, solo fallan las tareas de la variante release (`assembleRelease`, `bundleRelease`, `packageRelease`…), con el mensaje «Falta papercliff.keystoreProperties».
   - La configuración de Gradle no falla.
   - Sin la propiedad, `./gradlew :app:testDebugUnitTest` y `:app:assembleDebug` siguen funcionando.

2. **El archivo de firma**
   - Se lee con `java.util.Properties`.
   - `storeFile` puede ser absoluto o relativo a la carpeta del propio archivo.
   - Si el archivo no existe o le falta una de las cuatro claves, el error dice cuál.

3. **Nada de claves en el repositorio:** ni `*.jks`, ni `*.keystore`, ni `firma.properties`, ni `local.properties`. `.gitignore` ya los cubre; no hace falta tocarlo.

4. **Comprobación con una clave desechable**
   - En una carpeta temporal fuera del repositorio (`mktemp -d`), con `keytool -genkeypair … -storepass … -keypass …` en la propia orden.
   - `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties=<temporal>/firma.properties` tiene que dar `app/build/outputs/apk/release/app-release.apk`.
   - `apksigner verify --print-certs` (de `~/Android/Sdk/build-tools/36.1.0/`) tiene que mostrar el certificado de la clave desechable.
   - Comprueba también el mensaje de error sin la propiedad.
   - Al terminar, borra la carpeta temporal y la APK de prueba.
   - **Nunca** crees la clave de verdad ni toques `~/.config/papercliff/`.

5. **Sin R8:** `isMinifyEnabled` sigue en `false`, porque el plan no lo pide.

6. **`docs/superpowers/fase1-verificacion.md`**
   - Los 14 puntos del paso 5, sin marcar, cada uno con su resultado y una nota.
   - Arriba, cómo se instala (paso 4) y lo que ya se sabe de HyperOS (`docs/TRASPASO.md`, «El teléfono del usuario»):
     - hay que activar «Instalar vía USB» y confirmar en el teléfono;
     - no deja `adb install -g`, así que los permisos se conceden a mano;
     - «Inicio automático» viene bloqueado.
   - La fecha, la versión y los resultados los rellena el controlador en la 20b.

7. **Pruebas del paso 2**
   - Las de la JVM y `connectedDebugAndroidTest`, esta con `ANDROID_SERIAL=emulator-5554`.
   - El POCO puede estar conectado: sin `ANDROID_SERIAL`, Gradle instalaría en los dos. No le mandes nada al POCO.

8. **Commit:** `app/build.gradle.kts` y `docs/superpowers/fase1-verificacion.md`, con el mensaje «Fase 1: firma de la versión release y lista de verificación». El mensaje del plan («Fase 1: versión firmada y verificación en el POCO») queda para el commit de la 20b.
