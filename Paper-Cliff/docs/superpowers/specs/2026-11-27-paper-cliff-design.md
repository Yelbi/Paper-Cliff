# Paper Cliff — documento de diseño

- **Fecha:** 27/11/2026
- **Estado:** borrador para aprobación
- **Diseño de referencia:** [`design/Paper Cliff.dc.html`](../../../design/Paper%20Cliff.dc.html), un prototipo interactivo de 8 pantallas.
  - Toda la lógica y los textos están en `renderVals()`, al final del archivo.
  - Lo acompañan `design/img/*.webp` y `design/support.js`.
  - Es una copia exacta del original, que estaba en Descargas de la laptop de trabajo.
- **Historial de decisiones y hallazgos:** [`docs/TRASPASO.md`](../../TRASPASO.md).

---

## 1. Qué es y por qué

Paper Cliff es una app Android que **cambia el fondo de pantalla sola**. Tú armas *carruseles* con tus fotos y videos (o con fondos del catálogo de la app) y la app los va rotando cada cierto tiempo, también al desbloquear, al poner a cargar o con un doble toque en el inicio. La pantalla de bloqueo y la de inicio pueden llevar carruseles distintos. Además:

- **Vista previa con edición no destructiva:** encuadre, filtros, desenfoque y atenuado, viendo cómo queda con el reloj del bloqueo o con los iconos del inicio encima.
- **Editor de video** para usar un clip corto como fondo en movimiento.
- **Explorar:** colecciones de fondos libres para usar o rotar.
- **Horario y reglas:** cada parte del día con su carrusel (o siguiendo el sol real), y reglas por clima, lugar o batería que mandan sobre el horario.
- **Ahorro de batería** visible y configurable, **widget**, **botón en Ajustes rápidos** y **doble toque**.

El usuario la quiere para su teléfono (POCO X7 Pro, HyperOS 3) y **para cualquier teléfono Android de cualquier marca que admita fondos animados**, no solo el suyo. Por ahora se reparte instalando la APK directamente; no va a Google Play.

## 2. Objetivos, no objetivos y anti-objetivos

**Objetivos**
1. Que el fondo cambie de forma fiable **en cualquier marca**, sin pedirle a nadie que toque ajustes de batería del fabricante.
2. Cumplir todas las funciones del prototipo salvo las que se quitan en la §5, con su aspecto (colores, tipografías, espaciados, textos) en claro y oscuro.
3. Gasto de batería mínimo y visible para el usuario.
4. Que lo que se ve en la vista previa sea exactamente lo que queda de fondo.
5. Instalarla directamente (APK) en cualquier teléfono compatible. Por ahora **no se publica en Google Play** (decisión del usuario). Aun así se evita lo que costaría rehacer si algún día se publica, salvo el acceso a la galería (§3).

**No objetivos**
- Generar fondos con IA (quitado por el usuario).
- Usar las API de Pexels, Unsplash o Pixabay: las tres prohíben expresamente las apps de fondos de pantalla en sus normas.
- Efecto de profundidad (reloj detrás del paisaje): el reloj del bloqueo lo dibuja el sistema y una app no puede ponerlo detrás de la foto.
- iPhone (iOS no deja que una app cambie el fondo).
- Cuentas de usuario, sincronización en la nube, servidor propio o anuncios.
- Sonido en los fondos de video.
- Publicar en Google Play, por ahora.
- Teléfonos que no admiten fondos animados (muchos Android Go y algunos de gama baja): quedan fuera, sin un modo reducido (§3).

**Anti-objetivos** (cosas que la harían un fracaso aunque “funcione”)
- Que el fondo deje de cambiar **sin avisar**. Cualquier motivo de parada (ya no es el fondo activo, permiso retirado, álbum vacío, pausa por batería) se ve en la app y, si hay permiso, en un aviso.
- Gastar batería de forma notable o mantener el teléfono despierto.
- Cambiar el fondo mientras se usa el teléfono cuando el usuario eligió «Esperar a que se apague la pantalla».
- Provocar recargas del tema del sistema (colores de Material You) mientras se usa el teléfono.
- Que la vista previa y el fondo aplicado se vean distintos.

## 3. Restricciones

- **Android 10 o superior** (minSdk 29, como dice el prototipo); targetSdk el último estable (36).
- **Cualquier fabricante.** Se prueba en el POCO X7 Pro del usuario (HyperOS 3), en un emulador con Android 16 (hay que crearlo en la laptop personal) y, si aparece uno, en un Samsung.
- HyperOS no deja `adb install -g` ni `input tap`; los permisos se conceden a mano durante las pruebas.
- **Interfaz en español** (textos del prototipo). Todos los textos van en recursos para poder traducir después.
- **Tipografías incluidas en la app** (no se descargan): Space Grotesk y JetBrains Mono (licencia OFL) y Material Symbols Rounded (Apache 2.0), recortada a los iconos que se usan.
- **Contenido de Explorar solo con licencias que permitan este uso** (dominio público, CC0, CC BY, CC BY-SA) y mostrando el crédito.
- **Tiempo:** el servicio meteorológico MET Norway es gratis también para uso comercial con atribución (CC BY 4.0), pero **exige un User-Agent propio con un contacto**; uno genérico (`okhttp`, `Dalvik`…) recibe 403. Open-Meteo queda descartado porque su plan gratis es solo para uso no comercial.
- **Sin Google Play por ahora:** se instala la APK directamente, firmada con una clave de publicación propia que hay que guardar bien, como en Latidos.
  - Aun así no se usan permisos restringidos sin necesidad real (alarmas exactas, ubicación en segundo plano, servicios en primer plano permanentes), para no tener que rehacer nada si un día se publica.
  - **Excepción consciente:** la app lee toda la galería, como el prototipo: álbumes con contadores, Favoritos y «Usar todo el álbum» (decisión del usuario). Google Play solo lo permite a apps cuya función principal es gestionar fotos. Si algún día se publica, habrá que justificarlo ante Google o pasar a selector de fotos + carpetas (Fase 5).
- **Solo teléfonos que admiten fondos animados** (`android.software.live_wallpaper`).
  - Se declara en el manifiesto con `<uses-feature … required="true"/>`, que solo filtra en Google Play.
  - Instalando la APK a mano, Android no lo impide. Por eso la app lo comprueba al abrirse (`PackageManager.hasSystemFeature(FEATURE_LIVE_WALLPAPER)`) y, si falta, muestra una pantalla que explica que el teléfono no es compatible, en lugar de la bienvenida.

## 4. Enfoques considerados

### 4.1 Cómo se cambia el fondo (el motor)

| Enfoque | Qué es | Por qué sí / por qué no |
|---|---|---|
| **A. La app es el fondo animado** (elegido) | Paper Cliff se instala una vez como fondo animado (`WallpaperService`). El sistema lo mantiene vivo porque está en pantalla; la app dibuja la foto que toca y la cambia al encender la pantalla, al desbloquear, etc. | Funciona igual en cualquier marca sin «Inicio automático» ni ajustes de batería. Es la única forma de tener doble toque en el inicio, transiciones y videos. Gasto casi nulo: solo dibuja cuando cambia algo. Pide confirmar el fondo animado una vez. Que se vea en el bloqueo depende de la marca → plan B de la §6.2. |
| B. Tareas en segundo plano + fondo fijo | La app se despierta cada X minutos (WorkManager/alarmas) y pone una imagen con `WallpaperManager.setBitmap`. | Descartado. Cada marca mata las apps cerradas a su manera (Xiaomi «Inicio automático», Samsung «Aplicaciones en suspensión»…). WorkManager no baja de 15 min, y para menos hacen falta alarmas exactas, que el usuario tiene que activar a mano y Google Play restringe. Desde Android 8 una app cerrada no recibe «desbloqueado» ni «cargador conectado» sin una notificación fija permanente. |
| C. Lo que sugiere el prototipo, literal | Fondos fijos para fotos (B) y fondo animado solo para videos. | Hereda todos los problemas de B. |

Los teléfonos sin fondos animados quedan fuera (decisión del usuario). No se hace un modo reducido con el enfoque B para ellos.

### 4.2 Con qué se hacen las pantallas

| Enfoque | Por qué sí / por qué no |
|---|---|
| **Kotlin + Jetpack Compose, todo nativo** (elegido por el usuario) | Un solo lenguaje para motor, widget, mosaico y pantallas. La vista previa usa el mismo dibujo que el fondo real (objetivo 4). Galerías de miles de fotos y videos fluidas en teléfonos modestos. Coste: el diseño se rehace a mano, con comparación de capturas contra el prototipo (§8). |
| Capacitor + React (como Latidos) + nativo en Kotlin | Las pantallas saldrían casi copiadas del prototipo. Descartado: filtros, desenfoque y encuadre habría que hacerlos dos veces (CSS para la vista previa y nativo para el fondo) con riesgo de diferencias; galerías grandes y editor de video más pesados en una web; y el núcleo de la app es nativo de todas formas. |

### 4.3 De dónde sale el contenido de Explorar

| Enfoque | Por qué sí / por qué no |
|---|---|
| **Catálogo propio de imágenes libres** (elegido por el usuario) | Fotos de la NASA (dominio público, incluye videos), arte de museos liberado (CC0: The Met, Art Institute of Chicago) y fotos destacadas de Wikimedia Commons, con crédito. Lista publicada en internet que se amplía sin sacar versión nueva. Legal en cualquier Android y en Google Play, sin claves ni límites. Coste: cientos de fondos y no millones, pocos videos. |
| Explorar abre Pexels en el navegador | Descartado por el usuario. |
| API de Pexels / Unsplash / Pixabay | Prohibido por sus normas («You may not copy or replicate core functionality of Pexels (including making Pexels content available as a wallpaper app)»; Unsplash y Pixabay equivalentes). |

## 5. Cambios respecto al prototipo

1. **Sin IA:** fuera la tarjeta «Nuevo · IA» y la hoja «Crear con IA» de Explorar; «Descargar solo con Wi-Fi» pasa a decir «Galería y videos».
2. **Sin Profundidad:** fuera la herramienta «Profundidad» de la vista previa (quedan Encuadre, Filtros y Desenfoque) y el interruptor «Profundidad en el bloqueo» del paso 3 de crear carrusel.
3. **«Segundo plano» pasa a ser «Fondo animado»** en la bienvenida y en Ajustes › Permisos: el segundo requisito obligatorio es activar Paper Cliff como fondo (abre el selector del sistema). Texto de ayuda: «Para cambiar el fondo a tiempo, aunque la app esté cerrada».
4. **Explorar** usa el catálogo libre (§6.8). Categorías: las del prototipo que tengan contenido suficiente, más **Espacio** y **Arte**, que son las fuertes de las fuentes libres. «Populares esta semana» pasa a «Destacados»: sin servidor no hay datos reales de popularidad. Cada fondo muestra su crédito (autor · licencia · fuente).
5. **Datos reales en lugar de los de ejemplo:** hora y fecha reales en las maquetas de bloqueo (el prototipo fija «9:41 · jueves, 27 nov»), ciudad y tiempo reales en Horario, álbumes reales del teléfono. La app empieza sin carruseles; los del prototipo eran de demostración.
6. **Batería:** Android no deja que una app lea su propio consumo. Las cifras de Ajustes y de la tarjeta de Inicio son **estimaciones** calculadas con el trabajo real de la app (tiempo de CPU del proceso, segundos de video reproducidos, cambios hechos), marcadas con «≈» (§6.10).
7. **Atenuado:** el prototipo no lo guardaba al aplicar (`doApply` solo guarda filtro, escala y posición). Aquí se guarda con el resto de la edición.
8. **Crédito de MET Norway** junto al tiempo y una pantalla «Créditos y licencias» en Ajustes (catálogo, tiempo, tipografías, librerías).

## 6. Arquitectura

### 6.1 Motor del fondo (`WallpaperService`)

- Un único servicio de fondo animado que corre en el mismo proceso que la app, así comparte estado en memoria con las pantallas.
- **Dibuja solo cuando hace falta:** al cambiar de fondo, durante una transición, cuando cambia la superficie o mientras se ve un video. Con fotos y sin transición no hay bucle de dibujo.
- **Cuándo decide cambiar:** el motor mantiene «cuándo toca el siguiente cambio» de cada carrusel activo y lo evalúa en estos momentos: al hacerse visible (encender la pantalla, volver al inicio), con un temporizador mientras está visible, al apagarse la pantalla y con cada disparador (§6.3). Si «Esperar a que se apague la pantalla» está activo, un cambio vencido queda pendiente y se aplica al apagarse la pantalla, nunca a la vista del usuario.
- Mientras la pantalla está apagada **no hay temporizadores**: el siguiente cambio vencido se aplica al volver a verse. Así no se despierta el teléfono.
- **Siguiente imagen preparada de antemano**, decodificada al tamaño de la pantalla, para que el cambio sea instantáneo. Memoria acotada: actual + siguiente.
- **Colores del sistema (Material You):** el motor informa los colores del fondo (`onComputeColors`). Para no recargar el tema del sistema mientras se usa el teléfono, `notifyColorsChanged()` solo se llama cuando el cambio ocurre con la pantalla apagada o justo antes de apagarse. Hay que comprobar en la Fase 0 cómo reacciona cada sistema.
- **Detección de «no soy el fondo activo»:** la app comprueba `WallpaperManager.getWallpaperInfo()` al abrirse y al reanudarse. Si otro fondo reemplazó a Paper Cliff, Inicio muestra un aviso con «Activar» (y una notificación, si hay permiso).

### 6.2 Bloqueo e inicio

- El motor dibuja contenido distinto según dónde se ve:
  - Android 14 o más, si el sistema crea motores separados para bloqueo e inicio: `Engine.getWallpaperFlags()` / `onWallpaperFlagsChanged()`.
  - En los demás casos: según si el bloqueo está activo (`KeyguardManager.isKeyguardLocked()` al hacerse visible y al recibir `ACTION_USER_PRESENT`). Con el bloqueo activo dibuja el carrusel de bloqueo; al desbloquear pasa al de inicio con la transición elegida.
- **Plan B (bloqueo con foto fija):** en las marcas que no muestran un fondo animado de terceros en el bloqueo, la app pone una foto fija en el bloqueo (`setBitmap(…, FLAG_LOCK)`) y la cambia **cada vez que se apaga la pantalla**. El proceso sigue vivo porque el motor es el fondo del inicio y recibe `ACTION_SCREEN_OFF`. Con este plan B, los videos del carrusel de bloqueo se ven como su primer fotograma.
- **Cómo se elige el plan:** automático. Si con el bloqueo activo el motor nunca llega a hacerse visible, se usa el plan B. Además hay un ajuste «Pantalla de bloqueo: Animada / Foto fija (más compatible)» en Ajustes.
- **Destinos de un carrusel** (paso 3 de crear). Se guardan con el carrusel y valen siempre que se active, sea a mano, por una franja o por una regla (§6.7):
  - «Bloqueo e inicio»: el mismo carrusel en las dos.
  - «Solo bloqueo»: el inicio se queda con una foto fija. Por defecto, el fondo que se estaba viendo en el inicio; se puede cambiar.
  - «Solo inicio»: el bloqueo se queda fijo.
  - «Uno distinto en cada una»: este carrusel va al bloqueo y el inicio sigue con su propio carrusel.
- **Paper Cliff tiene que ser el fondo del inicio** para que nada de esto funcione. Si el usuario quiere conservar su fondo de inicio, lo elige como foto fija del inicio.

### 6.3 Disparadores

Todos funcionan porque el proceso del motor está vivo (receptores registrados en el propio motor, no en el manifiesto):

| Disparador | Cómo |
|---|---|
| Intervalo (1, 5, 10, 15, 30 min, 1 h, 6 h, 1 día) | §6.1 |
| Al desbloquear | `ACTION_USER_PRESENT`, solo si pasó al menos 1 minuto desde el último cambio (texto del prototipo). |
| Doble toque en el inicio | `setTouchEventsEnabled(true)` + detector de doble toque en `onTouchEvent`, solo con el inicio visible y el bloqueo desactivado. También `onCommand(COMMAND_TAP)` donde el lanzador lo envíe. Que lleguen los toques depende del lanzador: Fase 0. |
| Al conectar el cargador | `ACTION_POWER_CONNECTED` |
| Esperar a que se apague la pantalla | `ACTION_SCREEN_OFF` aplica el cambio pendiente. |
| Saltar desde la app, el widget o el mosaico | Llamada directa al motor (mismo proceso) o difusión interna. |
| Pausa | Pausa global (botón de Inicio). Pausa automática por batería baja (§6.10). |

### 6.4 Renderizador compartido (lo que ves es lo que queda)

- **Un solo renderizador OpenGL ES** dibuja el fondo del motor, la vista previa, el editor de video y las miniaturas que muestran ediciones. Así la vista previa es exactamente el fondo real.
- **Edición por elemento**, guardada aparte y sin tocar el original: encuadre (zoom y desplazamiento), filtro, desenfoque y atenuado.
- **Filtros:** los seis del prototipo con sus definiciones CSS exactas, convertidos a matrices de color con las fórmulas de la especificación Filter Effects del W3C:
  - Original: `none`
  - Papel: `sepia(.22) saturate(.85) brightness(1.04) contrast(.96)`
  - Mono: `grayscale(1) contrast(1.08)`
  - Frío: `saturate(.9) hue-rotate(-12deg) brightness(1.03)`
  - Cálido: `sepia(.3) saturate(1.25) hue-rotate(-8deg)`
  - Noche: `brightness(.68) contrast(1.12) saturate(.75)`
- **Desenfoque:** en fotos se calcula una vez por imagen y se guarda; dibujar no cuesta nada. Igual que el prototipo, al desenfocar se amplía un 6 % para ocultar los bordes.
- **«Desenfocar en el inicio»:** el motor dibuja la versión desenfocada en el inicio y la nítida en el bloqueo, con transición al desbloquear.
- **Transiciones:** Fundido (1,1 s, como el prototipo), Corte y Zoom suave (acercamiento suave con fundido).
- **Paneo con el inicio (parallax):** no está en el diseño, así que no se hace.

### 6.5 Videos

- **Editor:** recorte de 2 a 15 s, encuadre de 100 a 180 %, filtros, desenfoque de 0 a 20 px, velocidad 0,5×/1×/1,5×/2× y bucle «Repetir» o «Ida y vuelta», con «Fundido en el corte». La vista previa reproduce en vivo con el renderizador compartido (Media3 ExoPlayer → `SurfaceTexture`).
- **Al pulsar «Listo» se exporta un clip ya procesado** (Media3 Transformer usando los mismos efectos GL), sin audio y a la resolución de «Calidad de video» (Ahorro / Equilibrada / Alta). El motor solo decodifica y muestra, que es lo más barato en batería.
  - «Ida y vuelta»: se genera la parte inversa y se encadena con la normal.
  - «Fundido en el corte»: se funde el final con el principio para que el bucle no salte.
- **En el motor:** el video se reproduce solo mientras está visible y se pausa en cuanto deja de verse. Con «Videos en pausa con Ahorro de batería» y el ahorro del sistema activo, queda un fotograma fijo.
- **De dónde vienen:** videos del teléfono, importados desde otras apps y videos del catálogo.

### 6.6 Datos

- **Room (SQLite)** para carruseles, elementos (en orden), ediciones, franjas del horario, reglas y el estado de rotación. **DataStore** para ajustes.
- Las fotos del teléfono **no se copian**: se guardan por su URI de MediaStore. Si una desaparece, se salta y se quita del carrusel con un aviso discreto. Lo importado desde otras apps, lo descargado del catálogo y los clips exportados se guardan en el almacenamiento privado de la app.
- **«Usar todo el álbum»:** el carrusel guarda el álbum (bucket de MediaStore) y no una lista, así que las fotos nuevas entran solas. En Android 14, si el usuario dio acceso solo a algunas fotos, se trabaja con esas y se avisa.
- **Ritmo por carrusel:** intervalo, orden, transición y disparadores son de cada carrusel (el prototipo los tenía globales; ver §11). Los interruptores de Ajustes «Doble toque para cambiar» y «Cambiar solo con la pantalla apagada» funcionan como interruptores generales por encima de los de cada carrusel.
- **Orden aleatorio:** se baraja sin repetir hasta agotar la lista, y nunca repite el último al empezar una vuelta nueva.

### 6.7 Horario y reglas

- **Un solo horario para las dos pantallas**, como en el prototipo (una barra en Horario y en «Hoy»). Cada franja y cada regla eligen un carrusel, y ese carrusel se aplica en las pantallas de su **destino**, que se guarda con él (§6.2).
- **Cómo se decide el carrusel de cada pantalla.** Bloqueo e inicio se resuelven por separado, en este orden:
  1. Una anulación manual vigente para esa pantalla (ver abajo).
  2. La primera regla activa que se cumpla y cuyo carrusel cubra esa pantalla, según el orden de la lista (se pueden reordenar).
  3. La franja actual, si el horario está activado y su carrusel cubre esa pantalla.
  4. Lo asignado a mano a esa pantalla. Puede ser un carrusel o, tras aplicar uno «Solo bloqueo» o «Solo inicio», una foto fija.

  Ejemplo: si la franja Noche activa un carrusel «Solo bloqueo», el bloqueo lo muestra y el inicio sigue con lo suyo (otra regla, otra franja o lo asignado a mano). Las filas de Horario y de reglas llevan la misma etiqueta Bloqueo / Inicio / Ambas que «Mis carruseles».
- **Lo manual gana un rato.** Si el horario o una regla deciden una pantalla y el usuario cambia su carrusel a mano («Mis carruseles», «Crear y aplicar», «Rotar», «Aplicar fondo»), lo manual se queda **hasta la próxima franja** o **hasta que la regla deje de cumplirse o entre otra**. El aviso lo dice («… rota ahora en bloqueo hasta las 19:00»), e Inicio muestra «Manual hasta las 19:00 · Volver al horario». Se guarda como una anulación por pantalla con su caducidad; la respetan la resolución, el motor y el widget.
- **Franjas:** por defecto Mañana 06:00, Tarde 12:00 y Noche 19:00, como el prototipo. «Añadir franja» abre una hoja con hora de inicio y carrusel; tocar una franja abre la misma hoja.
- **«Seguir el sol»:** Mañana empieza al amanecer, Tarde al mediodía solar y Noche al atardecer. Se calcula en el teléfono (algoritmo solar de la NOAA) con la ubicación guardada; no hace falta internet.
- **Reglas de clima:** MET Norway Locationforecast 2.0 (`compact`). Coordenadas con un máximo de 4 decimales, caché según las cabeceras `Expires`/`Last-Modified` y como mucho una consulta por hora, siempre con User-Agent propio. Los `symbol_code` se agrupan en condiciones: lluvia, despejado, nublado, nieve y tormenta.
- **Reglas de lugar** («Al llegar a casa», radio configurable, 200 m por defecto): necesitan ubicación **precisa**. La ubicación se consulta **cuando el fondo se hace visible**, no en segundo plano. Si el motor no puede pedir ubicación «mientras se usa» (Fase 0), ver §11.
- **Reglas de batería:** «Batería por debajo de X %» (el prototipo las menciona en «Nueva regla: clima, lugar o batería»).
- La hoja para crear y editar reglas no está diseñada: se hace con los mismos componentes del prototipo (lista de tipos → condición → carrusel).
- **Ubicación para el tiempo y el sol:** la aproximada basta. Se guarda la última conocida; si no hay permiso, se puede elegir una ciudad a mano.

### 6.8 Explorar: catálogo libre

- **Script de curación** dentro del repositorio. Consulta las fuentes:
  - NASA Image and Video Library (`images-api.nasa.gov`, sin clave).
  - Wikimedia Commons (API con `extmetadata` para autor y licencia).
  - The Met Collection API (`isPublicDomain`).
  - Art Institute of Chicago (`is_public_domain` + IIIF).

  Se queda solo con licencias permitidas y tamaño suficiente para un teléfono (mínimo 1080 px en el lado corto, o recortable en vertical) y genera `catalog.json`: colecciones, categorías, título, autor, licencia, enlace a la fuente y URLs de vista previa y de archivo completo.
- **Las imágenes se descargan desde su fuente original** con un User-Agent propio. Nosotros solo publicamos el JSON.
- **El JSON se publica en una URL estática** (p. ej., GitHub Pages de la cuenta personal del usuario; pedir confirmación antes de crear o publicar nada) y la app trae una copia incluida para cuando no hay red.
- **Objetivo de la primera versión:** al menos 150 fondos y 10 videos (NASA y Commons), repartidos por categoría; las colecciones de la semana rotan solas.
- **«Colección de la semana»:** cada semana destaca otra colección. «Rotar» la descarga (respetando «Solo con Wi-Fi»; si hace falta, pregunta) y la pone como carrusel del bloqueo.
- **Búsqueda:** dentro del catálogo, por título, categoría y etiquetas.
- Las descargas grandes van por WorkManager con restricción de red; no tienen prisa.

### 6.9 Accesos rápidos

- **Widget 4×2:**
  - Muestra la imagen actual del bloqueo, el nombre del carrusel, «Siguiente fondo en» con cuenta atrás (`Chronometer` en cuenta atrás, sin actualizaciones constantes) y el botón saltar.
  - Se actualiza en cada cambio.
  - «Añadir al inicio» usa `requestPinAppWidget` donde el lanzador lo permita y, si no, muestra la instrucción del prototipo.
- **Mosaico «Cambiar fondo»** en Ajustes rápidos: `TileService`, con el carrusel como subtítulo. «Añadir» usa `requestAddTileService` en Android 13 o más; en los anteriores, una instrucción.
- **Doble toque:** §6.3.
- Si Paper Cliff no es el fondo activo, el widget y el mosaico lo dicen y abren la app.

### 6.10 Batería

- **Ajustes:**
  - «Pausar con batería baja» con umbral de 10, 15, 20 o 30 % (20 % por defecto).
  - «Videos en pausa con Ahorro de batería».
  - «Cambiar solo con la pantalla apagada».
  - «Calidad de video».
  - «Descargar solo con Wi-Fi».
- **Estimación de consumo:** se mide por hora el tiempo de CPU del proceso (`Process.getElapsedCpuTime`), los segundos de video mostrados y los cambios hechos, y se convierte en un porcentaje aproximado con coeficientes calibrados en la Fase 0. Con eso se dibujan las 24 barras y la cifra del día («≈ 0,6 %»). El «Impacto en batería» del editor de video empieza con la fórmula del prototipo y se recalibra con las mismas mediciones.

### 6.11 Bienvenida y permisos

- Antes de nada se comprueba que el teléfono admite fondos animados (§3).
- **Mismas tres pantallas del prototipo:**
  - **Bienvenida:** cinco tarjetas que rotan. Usan imágenes del catálogo incluidas en la app, para que funcione sin red.
  - **Permisos:**
    - Obligatorios: «Fotos y videos» (en Android 13 o más `READ_MEDIA_IMAGES` + `READ_MEDIA_VIDEO`; en Android 14 se acepta «Seleccionar fotos y videos»; en versiones anteriores `READ_EXTERNAL_STORAGE`) y «Fondo animado» (abre el selector con `ACTION_CHANGE_LIVE_WALLPAPER`; se comprueba al volver).
    - Opcionales: notificaciones y ubicación. La aproximada se pide para el tiempo; la precisa, solo al crear una regla de lugar.
  - **«¿Por dónde empezamos?»:** Con mis fotos / Con una colección / Con un video.
- Cambiar el fondo no necesita permiso en Android (`SET_WALLPAPER` se concede sin preguntar), como ya dice el prototipo.
- **Importar desde otras apps:** intents `ACTION_SEND` / `ACTION_SEND_MULTIPLE` con `image/*` y `video/*`. Uno solo abre la vista previa; varios abren «Crear carrusel» con ellos seleccionados.

### 6.12 Avisos y fallos visibles

- Un canal de notificaciones, «Avisos», para:
  - Paper Cliff dejó de ser tu fondo.
  - Carrusel en pausa por batería baja.
  - Un carrusel se quedó sin fotos o sin permiso.
- En Inicio, el punto «En curso / En pausa» refleja el estado real. Si el carrusel está parado por un problema, se muestra el motivo y cómo arreglarlo.

## 7. Pantallas

El aspecto, los textos y las interacciones son los del prototipo salvo lo indicado en la §5. Notas por pantalla:

- **01 Bienvenida y permisos:** §6.11. «Continuar» se habilita cuando los dos obligatorios están concedidos (pie «Faltan N obligatorios» / «Todo listo»).
- **02 Inicio:**
  - Arriba: selector Bloqueo/Inicio, punto «En curso / En pausa» y las tres tarjetas: AHORA (+ VIVO si es video, posición «04 / 12»), SIGUIENTE (en mm:ss) y DESPUÉS.
  - Toques en la tarjeta grande: un toque abre la vista previa del actual; dos toques cambian (si «Doble toque» está activo) o avisan de cómo activarlo.
  - Cuenta atrás grande, pausa, saltar, barra de progreso y la línea «Cada 10 min · aleatorio».
  - Tarjeta del carrusel con «Editar» y chips de disparadores.
  - «Hoy» con las franjas reales y la marca de ahora.
  - «Mis carruseles»: tocar uno lo asigna a la pantalla elegida.
  - Tarjeta de batería con la estimación.
  - Si un cambio vencido espera a que se apague la pantalla, la cuenta atrás lo dice («Al apagar la pantalla»).
- **03 Crear carrusel:**
  - Tres pasos.
  - **Paso 1, fuentes:**
    - «Mis fotos»: álbumes del teléfono con fotos y videos; los contadores son reales; incluye «Usar todo el álbum».
    - «Galería»: el catálogo de Explorar.
    - «Videos»: todos los videos del teléfono más los clips editados.
    - El número de cada miniatura marca el orden.
    - Al elegir un video propio se puede abrir el editor.
  - **Paso 2, ritmo:** sin cambios.
  - **Paso 3, destino:** destino, nombre, «Desenfocar en el inicio» y resumen.
  - Al editar un carrusel existente se empieza en el paso 2, como en el prototipo.
- **04 Editor de video:** §6.5. La duración del original es real, ya no los 0:24 fijos del prototipo. Entradas: «Con un video» de la bienvenida, un video propio en Crear y el botón «Editar» de la vista previa de un video.
- **05 Vista previa:**
  - Selector Bloqueo/Inicio y tres herramientas: Encuadre, Filtros y Desenfoque con Atenuar.
  - La hoja de herramientas se pliega para ver la maqueta completa.
  - «Aplicar fondo» abre «Aplicar en» (bloqueo / inicio / ambas) con «Añadir también a «…»»; desactivado, el fondo se queda solo hasta el siguiente cambio, como en el prototipo.
  - Los fondos del catálogo muestran su crédito.
- **06 Explorar:** §6.8.
- **07 Horario:** §6.7. Tiempo actual con ciudad y «actualizado hace N min», más el crédito de MET Norway.
- **08 Ajustes:** §6.9 y §6.10. Tema Sistema/Claro/Oscuro, «Pantalla de bloqueo: Animada / Foto fija», estado de permisos («Fondo animado: Activo»), «Créditos y licencias» y versión.
- **Navegación:** barra inferior con Inicio, Explorar, Horario y Ajustes. Crear, editor y vista previa son pantallas completas. Mensajes cortos tipo *toast* con los textos del prototipo.

## 8. Fidelidad al diseño y pruebas

- **Capturas de referencia:** se generan del prototipo con Playwright a 412×892, en claro y oscuro, para cada pantalla y estado importante. React, ReactDOM y Babel se empaquetan en local para no depender de unpkg; Latidos ya lo resolvió con `scripts/prototype-bundle.mjs` (repo `Yelbi/20-11`, rama `desarrollo`).
- **Comparación:** capturas de Compose en la JVM (p. ej., Roborazzi) contra esas referencias, con tolerancia, porque el texto nunca será idéntico píxel a píxel entre Chrome y Android.
- **`renderVals()` del prototipo como oráculo** de textos y formatos. Cada formateador se prueba contra él: `intLabel` («10 min», «1 h», «6 h», «1 día»), cuenta atrás `mm:ss` / `h:mm:ss`, decimales con coma («0,6 %», «1,5×»), «12 fondos · cada 10 min · aleatorio», etc.
- **Pruebas unitarias** de la lógica: rotación y orden aleatorio, resolución regla > franja > manual, cálculo solar, mapeo del tiempo, matrices de filtros (contra los valores del navegador), estimación de batería.
- **Pruebas instrumentadas** del motor en el emulador y verificación manual en el POCO, con una lista por fase.

## 9. Fases de entrega

Cada fase termina en una APK instalable y probada, como con Latidos.

- **Fase 0 — Prueba en dispositivos (desechable).** Un fondo animado mínimo que registra lo que pasa, para responder las preguntas de la §10 en el POCO, en el emulador y, si se puede, en un Samsung. Sus resultados pueden ajustar esta arquitectura; si cambian algo importante, se vuelve a hablar antes de seguir.
- **Fase 1 — Núcleo con tus fotos:**
  - Bienvenida y permisos.
  - Motor con fotos, transiciones y todos los disparadores, bloqueo e inicio y el plan B.
  - Inicio.
  - Crear y editar carrusel (Mis fotos).
  - Vista previa y Aplicar.
  - Importar desde otras apps.
  - Ajustes de batería, tema y permisos.
  - Widget, mosaico y avisos.
- **Fase 2 — Videos:** editor, exportación, reproducción en el motor, ahorro con videos y calidad de video.
- **Fase 3 — Explorar:** script de curación, catálogo publicado, descargas, créditos, categorías, colección de la semana, búsqueda y «Galería» en Crear.
- **Fase 4 — Horario y reglas:** franjas, seguir el sol, clima, lugar, batería y «Hoy» en Inicio.
- **Fase 5 — Preparar Google Play** (solo si el usuario decide publicar): identificador definitivo, política de privacidad, ficha de la tienda, formulario de seguridad de datos, firma de Play y la política de fotos de Google (declaración o cambio a selector + carpetas, §3).

## 10. Preguntas que responde la Fase 0

1. ¿HyperOS (y Samsung, si hay uno) muestra un fondo animado de terceros en la pantalla de bloqueo?
2. ¿Sabe el motor si se ve en el bloqueo o en el inicio? ¿Puede cambiar de imagen al desbloquear con transición?
3. ¿Llegan los toques del inicio al motor con el lanzador de HyperOS? ¿Choca con su «doble toque para bloquear»?
4. Con el motor en el inicio, ¿funciona el plan B (`setBitmap(FLAG_LOCK)` al apagar la pantalla) sin quitar el fondo animado?
5. ¿El proceso del motor sigue vivo y recibe `SCREEN_OFF`, `USER_PRESENT` y `POWER_CONNECTED` tras horas con la pantalla apagada y sin «Inicio automático»?
6. ¿Puede el motor pedir la ubicación «mientras se usa» estando visible?
7. ¿Provoca `notifyColorsChanged()` recargas del tema del sistema mientras se usa el teléfono?
8. ¿Cuánto consume en una noche y en un día de uso con cambios cada 10 min? (`dumpsys batterystats`). Sirve para calibrar la estimación.

## 11. Decisiones mías, para revisar

1. Renderizador OpenGL único para motor, vista previa y exportación (§6.4).
2. Ritmo por carrusel en lugar de global; los interruptores de Ajustes funcionan como generales (§6.6).
3. Plan B del bloqueo automático más un ajuste manual (§6.2).
4. «Solo bloqueo» deja en el inicio una foto fija elegible (§6.2).
5. MET Norway para el tiempo y cálculo solar local (§3, §6.7).
6. Categorías de Explorar adaptadas (+ Espacio y Arte) y «Destacados» en lugar de «Populares» (§5).
7. Estimación de batería con mediciones propias (§6.10).
8. Videos exportados ya procesados en lugar de efectos en vivo (§6.5).
9. Prioridad de reglas por orden de la lista (§6.7).
10. Si la Fase 0 muestra que el motor **no** puede pedir ubicación estando visible, la regla de lugar pediría ubicación «Todo el tiempo» como permiso opcional, avisando de que Google Play exige justificarlo. Alternativa: quitar las reglas de lugar y dejar las de clima con la última ubicación conocida.
11. Identificador provisional de la app `com.papercliff.app` (se confirma antes de publicar, porque no se puede cambiar después).
12. Solo español en la primera versión.
13. Un solo horario para las dos pantallas. El destino del carrusel decide dónde se aplica, y cada pantalla se resuelve por separado (§6.7).
14. Lo manual gana hasta la próxima franja o hasta que cambie la regla (§6.7).

## 12. A criterio de quien construya

Librerías concretas (Coil, Hilt o inyección manual, etc.), módulos del proyecto, detalles del renderizador GL y del desenfoque, lenguaje del script de curación, herramienta de capturas, icono de la app (en el estilo del diseño, para revisarlo con el usuario), diseño de las hojas de franja y de regla siguiendo los componentes del prototipo, y textos nuevos que no están en el prototipo (en el tono del prototipo).
