# Paper Cliff

App Android de fondos de pantalla que cambian solos. Se hace en Kotlin con Jetpack Compose, y el motor es un fondo animado (`WallpaperService`).

## Cómo trabajar con el usuario

- Responde siempre en español.
- Sé breve y céntrate en resultados. Para decidir, ofrece 2 o 3 opciones concretas con tu recomendación.
- Antes de pruebas que gasten cuota de servicios de pago, di cuántas peticiones vas a hacer y a qué servicio.
- Los planes marcan un commit local por tarea. Push y merge, solo cuando el usuario lo pida.

## Estado (2/12/2026)

- Diseño **aprobado** por el usuario, con las 14 decisiones de su §11: `docs/superpowers/specs/2026-11-27-paper-cliff-design.md`.
- Planes:
  - `docs/superpowers/plans/2026-11-30-fase0-sonda.md`: prueba desechable en el teléfono.
  - `docs/superpowers/plans/2026-11-30-fase1-nucleo.md`: la app con tus fotos, en 20 tareas. Ya incorpora los hallazgos de la Fase 0.
- **Fase 0 cerrada** (rama `fase0-sonda`; sus resultados están en `fase1-nucleo`): las 8 preguntas, con el día y la noche del 30/11, en `docs/superpowers/fase0-resultados.md`; `k` y `p` en su §8.
- **Fase 1** (rama `fase1-nucleo`, sale de `fase0-sonda`): las 20 tareas hechas y revisadas, más la revisión final de toda la rama con su ronda de arreglos (234 pruebas JVM y 14 instrumentadas en verde). Falta la 20b con el usuario: instalar la APK firmada en el POCO y repasar `docs/superpowers/fase1-verificacion.md`.
- **Clave de firma** (creada el 2/12 con el visto bueno del usuario): `~/.config/papercliff/` en la laptop Linux, fuera del repositorio. Se compila con `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`. No crear otra: sin esta no se puede actualizar la app instalada.
- Registro de ejecución de la Fase 1 (rulings, minors diferidos y notas para las tareas siguientes): `.superpowers/sdd/2026-11-30-fase1-nucleo/progress.md`. De esa carpeta, git guarda los `.md` menos `entorno.md`; los logs y diffs solo existen en las copias de la carpeta.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).

## Siguiente paso

Forma de ejecutar elegida por el usuario: la Fase 1 por subagentes (`superpowers:subagent-driven-development`), retomando desde `progress.md`.

1. Tarea 20b, con el usuario y el POCO conectado: instalar con `adb -s UWI749MFCMH6LN8H install -r app/build/outputs/apk/release/app-release.apk` (HyperOS pide confirmar en el teléfono), repasar los puntos de `docs/superpowers/fase1-verificacion.md` y hacer el commit «Fase 1: versión firmada y verificación en el POCO».
2. Después, `superpowers:finishing-a-development-branch` (push o merge solo si el usuario lo pide), con la lista de rulings de `progress.md`.
3. Falta saber si el fondo del POCO lo cambió el usuario o HyperOS (30/11 a las 18:50 y 1/12 a las 08:33; fila «extra» de los resultados de la Fase 0).

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
