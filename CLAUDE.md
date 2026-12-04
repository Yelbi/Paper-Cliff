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
- **Fase 1 terminada** (rama `fase1-nucleo`, sale de `fase0-sonda`; las dos ramas están en GitHub desde el 3/12, `main` sin fusionar): las 20 tareas, la revisión final y su ronda de arreglos (234 pruebas JVM y 14 instrumentadas en verde). El 3/12 la APK firmada quedó instalada en el POCO y el usuario confirmó que funciona (`docs/superpowers/fase1-verificacion.md`).
- **Clave de firma** (creada el 2/12 con el visto bueno del usuario): `~/.config/papercliff/` en la laptop Linux, fuera del repositorio. Se compila con `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`. No crear otra: sin esta no se puede actualizar la app instalada.
- Registro de ejecución de la Fase 1 (rulings, minors diferidos y notas para las tareas siguientes): `.superpowers/sdd/2026-11-30-fase1-nucleo/progress.md`. De esa carpeta, git guarda los `.md` menos `entorno.md`; los logs y diffs solo existen en las copias de la carpeta.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).

## Siguiente paso

1. `fase1-nucleo` (con la Fase 0) ya está en GitHub. Falta decidir si se fusiona en `main` (PR: https://github.com/Yelbi/Paper-Cliff/compare/main...fase1-nucleo). Merge, solo con el visto bueno del usuario.
2. Después, la Fase 2: escribir su plan con `superpowers:writing-plans` a partir del diseño, con lo que quedó fuera de la Fase 1 y los minors diferidos de `progress.md` (los marcados PRIORIDAD primero).
3. Para reinstalar en el POCO: `adb -s UWI749MFCMH6LN8H install -r app/build/outputs/apk/release/app-release.apk`. HyperOS pide confirmarlo en el teléfono.

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
