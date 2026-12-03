# Revisión final de la Fase 1: hallazgos que hay que arreglar

Revisión de toda la rama `fase1-nucleo` (9e7053d..f4928b0), hecha por un revisor con el modelo más capaz. Veredicto: «With fixes». Esta es la lista completa para la única ronda de arreglos. Los textos entre comillas latinas son del revisor, tal cual; las decisiones del controlador van marcadas como **Ruling**.

## Important

### 1. Un fallo de EGL tumba el proceso, que es a la vez la app y el fondo
«`RenderLoop.kt:74-81` (`draw()` → `win.makeCurrent()` l.76), `RenderLoop.kt:37-48` (`surfaceChanged`: `window?.release()` l.38 y `draw()` l.47) y `RenderLoop.kt:50-55` (`surfaceDestroyed` → `EglCore.makeNothingCurrent`) lanzan `IllegalStateException` (`EglCore.kt:47-58`). Se llaman fuera de `guarded` desde `PaperCliffWallpaperService.kt` (l.183, 190 y 194; l.177 en `onDestroy`) y desde el FrameCallback (`RenderLoop.kt:29`). Una caída del proceso no llama a `onDestroy`, así que no se encola `WallpaperCheckWorker`; si vuelve a caer en menos de 10 s, el sistema pone el fondo por defecto. Es justo el anti-objetivo «dejar de cambiar sin avisar». Arreglo: `try/catch(RuntimeException)` con log en `draw()`, en `surfaceDestroyed()` y en el release de `surfaceChanged`.»

### 2. `Rotation.reconcile` es O(n²) con orden Aleatorio
«`Rotation.kt:117`: `items.filter { it !in survivors.toSet() }` crea el conjunto una vez por cada elemento. Se llama en cada cambio (`CarouselRepository.kt:181`), en `save` (:77), en `applyMedia` (:209) y en `dropMissing` (:236). Con «Usar todo el álbum» y el orden por defecto (Aleatorio), n es el número de fotos del álbum: 5 000 fotos 0,38 s y 10 000 fotos 2,0 s en el JDK de escritorio (≈1 ms con el arreglo); en el teléfono, bastante más. El fundido al desbloquear, el doble toque y «Saltar» llegan segundos tarde, y se nota en la batería. Arreglo de una línea: `val kept = survivors.toSet(); survivors + items.filter { it !in kept }`.»

### 3. Con los ajustes por defecto, el widget cuenta en negativo e Inicio no dice «Al apagar la pantalla»
«`EngineController.kt:136` (R11) solo programa `Tick` para la pantalla visible y sin «Esperar». El widget sigue el carrusel del bloqueo y solo se refresca en `Tick`, `Advance`, `onReload` y `onCreate` (`PaperCliffWallpaperService.kt:276`, `:364`, `:247` y `:161`). `WidgetUpdater.countdown` (`WidgetUpdater.kt:74-84`) deja la cuenta corriendo aunque quede 0. «Esperar» viene activado por defecto, igual que el maestro «Cambiar solo con la pantalla apagada» (`SettingsRepository.kt:240`): con eso no hay ningún `Tick` con la pantalla encendida. En HyperOS (plan B) el bloqueo no lo tiene nunca, y R3 excluye el bloqueo con foto fija. Tras un rato de uso, o al encender después de un apagado largo, el Chronometer marca «−12:34». Con la app abierta, Inicio se queda en «00:00» en vez de «Al apagar la pantalla» (`HomeUiState.kt:120,147`), que la spec §7 pide.»

**Ruling:** las cuatro partes que propone el revisor.
- (a) En R11, con la pantalla encendida, se programa `Tick` en el próximo vencimiento **futuro** de cualquier plan, nunca en uno ya vencido (para no entrar en un bucle). Cambia R11 del plan y su prueba `tick_onlyForVisibleNoWait_atNextDue`: actualízala y añade la prueba del caso con «Esperar».
- (b) `countdown()` no corre si `remaining <= 0`.
- (c) El widget se refresca también en `ScreenOn` y `UserPresent`.
- (d) `refresh` serializado (`Mutex` o `Channel.CONFLATED`): es el minor de la T19.
- Inicio enseña «Al apagar la pantalla» cuando el cambio de su pestaña está pendiente.

### 4. El primer carrusel con el destino por defecto deja el inicio sin carrusel y un aviso falso
«`CreateViewModel.kt:91` usa DISTINCT por defecto, como piden las Restricciones globales. En `CarouselRepository.kt:127-130`, `freezeIfSame` deja el inicio en `None`. En HyperOS el motor dibuja el inicio con el color liso y publica `NO_ITEMS` (`PaperCliffWallpaperService.kt:403`). Inicio, que abre con la pestaña Bloqueo, muestra «"Cámara" se quedó sin fotos» (`HomeUiState.kt:118`), y eso es falso. Los puntos 2 a 5 de `docs/superpowers/fase1-verificacion.md` fallarán tal como están escritos, porque el inicio no tiene carrusel: ni cambio al desbloquear ni doble toque.»

**Ruling (opción A del revisor):**
- Si el inicio no tiene carrusel asignado, el destino por defecto de un carrusel nuevo en Crear es «Bloqueo e inicio» (BOTH). Si lo tiene, sigue siendo «Uno distinto en cada una». El usuario puede cambiarlo en el paso 3, como siempre.
- Una pantalla sin carrusel ni foto asignada (`None`) no publica `NO_ITEMS`.
- Una prueba de cada cosa.

### 5. Los problemas del motor no dicen de qué pantalla son
«Hay un solo `problem` por motor y lo fija solo `refresh()` de la pantalla que se dibuja (`PaperCliffWallpaperService.kt:398-405`). `writeStaticLock` (:380-387) sale en silencio si el bloqueo no tiene foto. En HyperOS, si el carrusel del bloqueo se queda sin fotos, no hay aviso ni barra en Inicio: el bloqueo se queda congelado sin explicación (anti-objetivo 1). Al revés, un `NO_ITEMS` del inicio se atribuye al carrusel de la pestaña que esté elegida (`HomeUiState.kt:117-118`). Arreglo: un problema por pantalla; `writeStaticLock` lo calcula para el bloqueo y avisa al entrar en él; la barra de Inicio mira el problema de su pestaña.»

### 6. No hay notificación cuando se retira el permiso de fotos
«La spec §6.12 y el anti-objetivo 1 la exigen. `NO_PERMISSION` solo cambia `problem` (`PaperCliffWallpaperService.kt:312-314` y `:408-411`), y `Alerts` (`Alerts.kt:16-35`) no tiene ese caso: el fondo pasa a color liso sin avisar.»

**Ruling:**
- Al **entrar** en `NO_PERMISSION`, y solo en motores que no son de vista previa, se publica un aviso con id fijo.
- Título: «Paper Cliff no puede ver tus fotos» (el de la barra de Inicio). Texto: «Toca para revisar el permiso de fotos.».
- Al tocarlo se abre la app, cuya pantalla de Inicio ya enseña «Abrir ajustes».
- Va con el mismo patrón que los otros avisos: canal «Avisos», `areNotificationsEnabled()` y sin excepciones.

### 7. `MainActivity` es exportada y acepta cualquier `EXTRA_IMPORTED`
«`MainActivity.kt:86-88`. Otra app puede abrir la vista previa con una clave arbitraria y, si el usuario aplica, guardarla en la base de datos. El impacto es bajo, pero es un límite de confianza y el arreglo es una línea: aceptar solo `file://` bajo `filesDir/imported/`.» Con una prueba.

### 8. `ImportCopier` no tiene tope de tamaño
«`ImportCopier.kt:67-83`; `ImportActivity` es exportada. Una app maliciosa podría llenar el almacenamiento con un flujo sin fin, y en uso normal cada imagen compartida que no se conserva queda copiada para siempre.»

**Ruling:** tope de 50 MB por archivo. Lo que pase del tope se salta y se borra la copia a medias, igual que lo ilegible, y lleva una prueba. La limpieza de `imported/` sigue diferida.

## Minors que hay que arreglar ya

9. **Fuga de la actividad (T14):** `PaperCliffRoot.kt:83-85`, la lambda del inicializador del ViewModel captura la actividad. Usar `applicationContext`.
10. **La tarjeta grande y las laterales de Inicio no atenúan (T17):** `EditedImage` en `HeroStack.kt:73-84`. Dibujar encima un rectángulo negro con alfa `dimPct / 100`, como el motor. Se ve tras aplicar «Noche» con un 30 %.

## Documento de verificación (`docs/superpowers/fase1-verificacion.md`)

11. Lo que hay que cambiar o añadir:
    - **Puntos 2–3:** con el Ruling 4, el primer carrusel («Cámara» entero, cada 1 min) sale con «Bloqueo e inicio». Para comprobar carruseles distintos hay que crear un segundo carrusel con «Uno distinto en cada una»: el bloqueo se queda con el nuevo y el inicio sigue con «Cámara».
    - **Instalación:** `adb -s UWI749MFCMH6LN8H install -r app/build/outputs/apk/release/app-release.apk`, porque sin `-s` falla si el emulador también está conectado.
    - **Compilación:** con ruta absoluta en `-P`: `-Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`.
    - **Comprobaciones nuevas:**
      - con la pantalla encendida más tiempo que el intervalo, el widget nunca enseña negativos (se queda en 00:00) e Inicio dice «Al apagar la pantalla»;
      - al reiniciar el teléfono, los carruseles conservan sus fotos;
      - con «Cámara» entero, el cambio al desbloquear llega sin retraso.

## Fuera de esta ronda

El resto de los minors y el triage del revisor siguen diferidos y están en `progress.md`. No los toques.
