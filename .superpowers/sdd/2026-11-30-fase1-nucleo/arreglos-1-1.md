# Ronda de arreglos 1.1 (antes de la Fase 2)

El usuario la pidió el 3/12 («Continua con los arreglos antes de pasar con la fase 2»). Son cinco pendientes que la revisión final dejó diferidos, en `progress.md`. La app ya es el fondo diario del usuario en su POCO, así que lo que importa es que no se caiga, que avise cuando algo falla y que no gaste de más.

## 1. `RenderLoop.release()` puede tumbar el proceso al destruir el motor
- **Qué pasa:** en `onDestroy` del motor, `RenderLoop.release()` llama a `renderer.release()` y `egl.release()` sin proteger (`progress.md`, revisión final). Una `IllegalStateException` o `GLException` de EGL cierra el proceso, que es el de la app.
- **Qué hacer:** protegerlas como `draw()` y `releaseWindow()` (`catch (RuntimeException)` con log). Así un fallo al liberar no impide liberar lo demás.

## 2. En HyperOS, el bloqueo no avisa cuando su carrusel de álbum se queda sin fotos
- **Qué pasa:** con el plan B, la resolución 15 solo emite `WriteStaticLock` con `itemCount > 0`. Si el álbum del carrusel del bloqueo se queda con 0 fotos, nunca se evalúa el bloqueo. No hay `NO_ITEMS` para `LOCK`, ni barra en Inicio, ni aviso, y el bloqueo se queda con su última foto sin explicación (anti-objetivo 1).
- **Qué hacer:** cuando el bloqueo tiene carrusel y su plan tiene 0 fotos, el motor publica `NO_ITEMS` para `LOCK` y avisa una sola vez al entrar en ese estado (`ScreenProblems`), como ya hace con el inicio.
  - Se evalúa en los momentos en que ya se evalúa el bloqueo: al apagar la pantalla y al recargar.
  - La foto fija que hubiera se queda como está.
- **Prueba:** carrusel de bloqueo con álbum vacío en plan B → `NO_ITEMS` en `LOCK` y un solo aviso.

## 3. Un error inesperado en una pantalla cierra la app (y con ella el fondo)
- **Qué pasa:** los `viewModelScope.launch` de los ViewModel solo capturan `SecurityException` donde ya se vio que hacía falta. Cualquier otro fallo de la base de datos o de un repositorio en Inicio, Crear, Vista previa, Ajustes o Bienvenida cierra el proceso, y como lo comparten, también reinicia el fondo.
- **Qué hacer:** una sola protección compartida para esos `launch`, por ejemplo un `CoroutineExceptionHandler` o una función de lanzamiento segura, en el estilo del código.
  - Anota el error y muestra un aviso genérico.
  - Donde ya hay un mensaje propio (`SecurityException` → «Paper Cliff no puede ver tus fotos»), ese se queda.
  - `CancellationException` nunca se captura.
- **Ruling (texto nuevo):** «Algo salió mal. Vuelve a intentarlo.», en `strings.xml`.
- **Prueba:** un repositorio que lanza `IllegalStateException` en una acción → la app no cae y sale el aviso.

## 4. Con álbumes grandes, la galería se lee entera varias veces por suceso
- **Qué pasa:** entre `CarouselRepository.preResolve` (líneas 159-163 y otras), `FrameSource` (106-112) y `loadConfig` del servicio, cada apagado lee la lista completa de un álbum entre 4 y 10 veces. Con «Cámara» entero, eso es tiempo y batería.
- **Ruling:**
  - Un caché de la lista de cada álbum dentro de `MediaStoreRepository`, que es el único sitio que habla con MediaStore, así que sirve para todos los que lo llaman.
  - Se invalida con un `ContentObserver` sobre las imágenes de MediaStore: cualquier alta, baja o cambio en la galería lo vacía.
  - No necesita caducidad por tiempo: al retirar un permiso de ejecución, Android termina el proceso y el caché desaparece con él.
  - Debe seguir valiendo lo que ya funciona: la foto borrada (`FileNotFoundException` → `dropMissing`) y la falta de permiso (`SecurityException` → `NO_PERMISSION`).
- **Prueba:** dos lecturas seguidas del mismo álbum hacen una sola consulta, y tras un cambio notificado se vuelve a consultar.

## 5. Las fotos compartidas que no se usan se quedan para siempre en `filesDir/imported/`
- **Ruling:**
  - Al arrancar la app (`PaperCliffApp`, en segundo plano), se borran los archivos de `imported/` con más de 24 h que no use nada: ni la lista de fotos de un carrusel, ni una asignación de pantalla con foto fija, ni el estado de rotación.
  - Las 24 h protegen una vista previa abierta.
  - Nunca se borra un archivo que esté en uso: ante la duda, se conserva.
- **Prueba:**
  - un archivo viejo sin usar se borra;
  - uno viejo en uso se conserva;
  - uno reciente sin usar se conserva.

## Para todos
- Primero la prueba que falla y después el arreglo, cada uno con su prueba JVM (el 1 puede ir sin ella si solo probaría un doble de EGL).
- Suite JVM completa (234 en verde ahora) e instrumentadas en el emulador con `ANDROID_SERIAL=emulator-5554` (14 en verde).
- Capturas con el umbral de 0,04 sin tocar.
- Nada de nada en el POCO: ni instalar ni mandarle órdenes. El controlador reinstala al final, con el usuario.
- Commits pequeños en español, uno por punto, con `git commit -F` y la línea `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Nunca `progress.md`, claves ni `local.properties`. Sin push.
