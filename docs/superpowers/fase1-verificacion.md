# Fase 1: verificación en el POCO

- Fecha: _(se rellena en la 20b)_
- Versión: _(se rellena en la 20b)_
- Teléfono: POCO X7 Pro, HyperOS 3.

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
| 1 | Bienvenida, permisos, «Activar» abre el selector y, al volver, aparece «Listo». | [ ] | | |
| 2 | Crear un carrusel con «Cámara» entero, cada 1 min. Como el inicio aún no tiene carrusel, el destino ya sale en «Bloqueo e inicio»: se deja así. Inicio no dice «se quedó sin fotos» en ninguna pestaña. | [ ] | | |
| 3 | Crear un segundo carrusel con otras fotos y «Uno distinto en cada una»: el bloqueo pasa al nuevo y el inicio sigue con «Cámara». Los dos muestran carruseles distintos y el cambio ocurre al apagar la pantalla («Esperar» activado). | [ ] | | |
| 4 | Al desbloquear cambia el inicio con fundido (solo si pasó 1 min). | [ ] | | |
| 5 | El doble toque en un hueco del inicio cambia el fondo. | [ ] | | |
| 6 | El cargador cambia el fondo si el disparador está activo. | [ ] | | |
| 7 | La vista previa con filtro, desenfoque y atenuado queda igual como fondo. | [ ] | | |
| 8 | «Solo hasta el próximo cambio» vuelve al carrusel tras el siguiente cambio. | [ ] | | |
| 9 | Compartir una foto desde la galería abre la vista previa. | [ ] | | |
| 10 | Ajustes: el umbral de batería, el modo de bloqueo, el tema y los créditos funcionan. | [ ] | | |
| 11 | Widget y mosaico. | [ ] | | |
| 12 | Borrar una foto del carrusel desde la galería: el carrusel sigue sin pantallas negras (Review Focus 1). | [ ] | | |
| 13 | Poner otro fondo: llega el aviso (Review Focus 5). | [ ] | | |
| 14 | El icono provisional, para revisarlo con el usuario. | [ ] | | |
| 15 | Con la pantalla encendida más tiempo que el intervalo, el widget nunca enseña negativos (se queda en 00:00) e Inicio dice «Al apagar la pantalla». | [ ] | | |
| 16 | Al reiniciar el teléfono, los carruseles conservan sus fotos. | [ ] | | |
| 17 | Con «Cámara» entero, el cambio al desbloquear llega sin retraso. | [ ] | | |
