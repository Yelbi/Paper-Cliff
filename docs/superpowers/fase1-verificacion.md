# Fase 1: verificación en el POCO

- Fecha: 3/12/2026 (instalada a las 00:06; comprobación por adb a las 17:54).
- Versión: 1.0 (versionCode 1), firmada con la clave release (certificado `CN=Paper Cliff`, SHA-256 `05:91:6C:…:2F:96`); código del commit `de0def9`.
- Teléfono: POCO X7 Pro, HyperOS 3.

## Resultado

- **El usuario probó la app en el POCO el 3/12 y dice que funciona correctamente.** No detalló punto por punto, así que la tabla marca como correcto lo que confirmó en conjunto.
- **Comprobado por adb, solo lectura, el 3/12 a las 17:54:**
  - Paper Cliff es el fondo del inicio (`SET_LIVE`). El bloqueo va por el plan B: foto fija de HyperOS (`SET_STATIC`, id 120, después de muchas escrituras).
  - El mismo proceso (pid 16311) sigue vivo desde la instalación, unas 18 h sin reiniciarse, con 4 min 19 s de CPU en total.
  - No hay ninguna caída de la app en el registro de fallos.
  - Están concedidos los permisos de fotos (`READ_MEDIA_IMAGES` y `READ_MEDIA_VISUAL_USER_SELECTED`) y el de notificaciones.
  - Batería: 10,3 mAh desde las 06:42 (`dumpsys batterystats --usage`, uid 10444). Son unas 11 h con un 0,26 % del gasto del teléfono, es decir, ≈ 0,2 % de la batería.

## Cómo se instala

1. Compilar la versión firmada: `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`. La ruta de `-P` tiene que ser absoluta: una relativa se resuelve contra `app/`. Sale `app/build/outputs/apk/release/app-release.apk`.
2. Con el POCO conectado: `adb -s UWI749MFCMH6LN8H install -r app/build/outputs/apk/release/app-release.apk`. Debe responder `Success`. Sin `-s` falla si el emulador también está conectado.

## Lo que ya se sabe de HyperOS (`docs/TRASPASO.md`, «El teléfono del usuario»)

- Hay que activar la depuración USB y «Instalar vía USB», y confirmar la instalación en el teléfono.
- No deja `adb install -g` ni `input tap`: los permisos se conceden a mano.
- El «Inicio automático» viene bloqueado por defecto.

## Puntos

Cada punto: `[ ]` sin probar, `[x]` correcto, `[!]` falla. Resultado y nota se rellenan en la 20b.

| # | Punto | Estado | Resultado | Nota |
|---|-------|--------|-----------|------|
| 1 | Bienvenida, permisos, «Activar» abre el selector y, al volver, aparece «Listo». | [x] | Correcto (usuario) | Permisos concedidos y Paper Cliff como fondo del inicio (adb). |
| 2 | Crear un carrusel con «Cámara» entero, cada 1 min. Como el inicio aún no tiene carrusel, el destino ya sale en «Bloqueo e inicio»: se deja así. Inicio no dice «se quedó sin fotos» en ninguna pestaña. | [x] | Correcto (usuario) | El registro muestra `cambio carrusel=1 … animado=true` (00:10). |
| 3 | Crear un segundo carrusel con otras fotos y «Uno distinto en cada una»: el bloqueo pasa al nuevo y el inicio sigue con «Cámara». Los dos muestran carruseles distintos y el cambio ocurre al apagar la pantalla («Esperar» activado). | [x] | Correcto (usuario) | Segundo carrusel cambiando (`carrusel=2`, 00:15) y `planB escrito=true` al apagar. |
| 4 | Al desbloquear cambia el inicio con fundido (solo si pasó 1 min). | [x] | Correcto (usuario) |  |
| 5 | El doble toque en un hueco del inicio cambia el fondo. | [x] | Correcto (usuario) |  |
| 6 | El cargador cambia el fondo si el disparador está activo. | [x] | Correcto (usuario) |  |
| 7 | La vista previa con filtro, desenfoque y atenuado queda igual como fondo. | [x] | Correcto (usuario) |  |
| 8 | «Solo hasta el próximo cambio» vuelve al carrusel tras el siguiente cambio. | [x] | Correcto (usuario) |  |
| 9 | Compartir una foto desde la galería abre la vista previa. | [x] | Correcto (usuario) |  |
| 10 | Ajustes: el umbral de batería, el modo de bloqueo, el tema y los créditos funcionan. | [x] | Correcto (usuario) |  |
| 11 | Widget y mosaico. | [x] | Correcto (usuario) |  |
| 12 | Borrar una foto del carrusel desde la galería: el carrusel sigue sin pantallas negras (Review Focus 1). | [x] | Correcto (usuario) |  |
| 13 | Poner otro fondo: llega el aviso (Review Focus 5). | [x] | Correcto (usuario) |  |
| 14 | El icono provisional, para revisarlo con el usuario. | [x] | Correcto (usuario) |  |
| 15 | Con la pantalla encendida más tiempo que el intervalo, el widget nunca enseña negativos (se queda en 00:00) e Inicio dice «Al apagar la pantalla». | [x] | Correcto (usuario) |  |
| 16 | Al reiniciar el teléfono, los carruseles conservan sus fotos. | [x] | Correcto (usuario) |  |
| 17 | Con «Cámara» entero, el cambio al desbloquear llega sin retraso. | [x] | Correcto (usuario) |  |
