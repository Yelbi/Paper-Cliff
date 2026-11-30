# Traspaso — Paper Cliff

**Fecha:** 27/11/2026. Se escribió en la laptop de trabajo para seguir en la laptop personal.

## Dónde quedamos

- El 30/11/2026 el usuario **aprobó el diseño**: [`docs/superpowers/specs/2026-11-27-paper-cliff-design.md`](superpowers/specs/2026-11-27-paper-cliff-design.md).
- Planes escritos:
  - [Fase 0, sonda](superpowers/plans/2026-11-30-fase0-sonda.md)
  - [Fase 1, núcleo](superpowers/plans/2026-11-30-fase1-nucleo.md)
- Falta que el usuario elija cómo se ejecutan.
- **Todavía no hay código.**
- Siguiente paso: la Fase 0, una prueba en el POCO conectado por USB.

## Qué hay en el repositorio

| Ruta | Qué es |
|---|---|
| `design/Paper Cliff.dc.html` | Prototipo original. Se abre en el navegador y necesita internet: carga React, ReactDOM y Babel de unpkg. Panel izquierdo: pantallas; panel derecho: notas de diseño. |
| `design/support.js`, `design/img/` | Motor del prototipo e imágenes de ejemplo (ids de picsum). Solo sirven de referencia; la app no las incluye. |
| `design/thumbnail.png` | Miniatura del prototipo. |
| `docs/superpowers/specs/…-design.md` | El diseño. |
| `CLAUDE.md` | Contexto y reglas para Claude Code. |

## Decisiones del usuario, en orden

1. Hacer la app de fondos del prototipo «Paper Cliff» para su celular.
2. **Quitar la IA** de Explorar.
3. Que funcione en **cualquier teléfono Android, de cualquier marca**, no solo el suyo.
4. Pidió Pexels. No se puede (ver hallazgos), así que eligió un **catálogo propio de imágenes libres**: NASA, arte de museos en dominio público y destacadas de Wikimedia Commons.
5. **Kotlin + Jetpack Compose, todo nativo** (enfoque A), con el motor como fondo animado.
6. **No se publica en Google Play por ahora.** Por eso, acceso completo a la galería, como en el prototipo.
7. **Los teléfonos sin fondos animados quedan fuera**, sin un modo reducido.
8. Guardar todo en GitHub para seguir en su laptop personal.

Lo que propuso Claude y el usuario no ha revisado todavía: la §11 del diseño.

## Hallazgos que condicionan el diseño

- **Pexels prohíbe las apps de fondos.** Sus [normas de la API](https://www.pexels.com/api/documentation/) dicen: «You may not copy or replicate core functionality of Pexels (including making Pexels content available as a wallpaper app)». Su [licencia](https://www.pexels.com/license/) dice: «Don't redistribute or sell the photos and videos on other stock photo or wallpaper platforms».
- **Unsplash y Pixabay, igual.** Las [normas de Unsplash](https://help.unsplash.com/api-guidelines/guideline-replicating-unsplash) ponen las apps de fondos como ejemplo de lo prohibido. Los [términos de Pixabay](https://pixabay.com/service/terms/) tratan los fondos de pantalla como uso «standalone», que no está permitido.
- **NASA:** sus imágenes por lo general no tienen copyright en EE. UU. Sí hay que evitar que parezca que la NASA respalda la app, no usar sus logotipos y mirar el crédito de cada imagen, porque las de terceros pueden tener otra licencia ([normas de la NASA](https://www.nasa.gov/nasa-brand-center/images-and-media/)).
- **El tiempo:** MET Norway es gratis también para uso comercial, con licencia CC BY 4.0 y un **User-Agent propio obligatorio** (los genéricos reciben un 403; ver sus [términos](https://api.met.no/doc/TermsOfService)). Open-Meteo gratis es solo para uso no comercial ([términos](https://open-meteo.com/en/terms)).
- **Google Play y las fotos:** `READ_MEDIA_IMAGES` y `READ_MEDIA_VIDEO` solo se permiten a apps cuya función central es gestionar fotos. Las demás deben usar el selector de fotos del sistema. Se aplica desde el 28/5/2025 ([política](https://support.google.com/googleplay/android-developer/answer/14115180)). Solo importa si un día se publica.
- **Android Go** trae los fondos animados desactivados por defecto ([documentación](https://developer.android.com/guide/topics/androidgo)).
- **`WallpaperService.Engine.getWallpaperFlags()`** existe desde la API 34 y dice si el motor dibuja el bloqueo o el inicio. `onApplyWallpaper(int)` es de la API 36.
- **Por qué no se usan tareas en segundo plano:**
  - Cada marca cierra las apps a su manera (Xiaomi con «Inicio automático», Samsung con «Aplicaciones en suspensión»…).
  - WorkManager no baja de 15 minutos.
  - Desde Android 8, una app cerrada no recibe `USER_PRESENT` ni `POWER_CONNECTED`.
  - Las alarmas exactas exigen un permiso que el usuario tiene que activar a mano.
- **«Profundidad»** (reloj detrás del paisaje) **es imposible**: el reloj del bloqueo lo dibuja el sistema (SystemUI).

## El teléfono del usuario

- **POCO X7 Pro con HyperOS 3.** Una vez dijo «samsung»: conviene preguntarle si también tiene un Samsung, porque serviría para probar.
- **Lo que ya se sabe de HyperOS** (por la app Latidos):
  - No deja `adb install -g` ni `input tap`, así que los permisos se conceden a mano.
  - El «Inicio automático» viene bloqueado por defecto.
  - Para instalar por USB hay que activar la depuración USB y «Instalar vía USB».

## Para seguir en la laptop personal

1. Clonar el repo: `git clone https://github.com/Yelbi/Paper-Cliff.git`.
2. Instalar Android Studio (SDK de Android 16, emulador y JDK 17 o superior) y crear un emulador con Android 16.
3. Abrir Claude Code en la carpeta. `CLAUDE.md` le da el contexto. Pedirle que revise el diseño y, si se aprueba, que siga con el plan.
4. El script `scripts/prototype-bundle.mjs` de Latidos (repo `Yelbi/20-11`, rama `desarrollo`) sirve para generar las capturas de referencia del prototipo sin internet.
