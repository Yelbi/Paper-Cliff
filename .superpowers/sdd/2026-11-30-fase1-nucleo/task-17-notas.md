# Tarea 17: lo que dejan las tareas anteriores

Decisiones del controlador y notas de las Tareas 12–16 que el brief no puede saber. Si algo choca con el brief, manda esto: está en el registro como ruling.

## «Lo que ves es lo que queda» (Tarea 12)

1. **Cómo decodifica el motor.** `BitmapLoader` decodifica solo la región visible de la foto (`visibleSourceRect` con la edición), escalada para cubrir la superficie sin ampliar y con un tope de 24 MP para el intermedio (`decodeSize`). El `RenderFrame` del motor usa el recorte completo. Ver engine/BitmapLoader.kt y engine/FrameSource.kt.
2. **La vista previa no puede redecodificar en cada gesto**, así que guarda la foto entera (a tamaño de cubrir la vista) y recorta en la GPU con el `SrcRect` de `visibleSourceRect`, como hace `WallpaperRenderer`. Para que se vea igual que el fondo:
   - **Desenfoque.** El fondo aplica `blurSigmaPx(px, anchoSuperficie)` en píxeles del dispositivo y no crece con el zoom (ruling de la Tarea 12, por la restricción global «El desenfoque en píxeles del dispositivo es px × anchoSuperficie / 412»). Con la foto entera en memoria, la sigma en píxeles del bitmap es `blurSigmaPx(px, anchoVista) ÷ (cover × s)`, con `cover = max(anchoVista/anchoBitmap, altoVista/altoBitmap)` y `s = zoom/100 × 1,06`.
   - **Filtro y atenuado**: los mismos `FilterName.steps()` y `dimPct/100` que el motor.
   - **Color**: decodificar en sRGB (`ImageDecoder.setTargetColorSpace(SRGB)`), como el motor; el renderizador no gestiona espacios de color.
3. **`apply()` y el motor.** `apply()` guarda la edición (con el atenuado), llama a `applyMedia` y a `engineHub.reload()`. El motor vuelve a decodificar la región visible con la edición nueva al recargar (sus cachés van por foto + superficie + encuadre).

## Pantallas (Tareas 13–16)

4. **ViewModel por ruta.** Con nuestro navegador, `viewModel()` queda ligado a la actividad: dale a `PreviewViewModel` una clave por instancia de ruta (la foto y el origen), como hizo Crear (Tarea 16, UUID en `rememberSaveable`).
5. **Márgenes.** La vista previa no tiene barra inferior: aplica tú el margen de la barra de navegación (la raíz solo pone `statusBarsPadding`). Sus avisos van a 28 dp (brief de la Tarea 13); comprueba que el `ToastHost` de la raíz use ese margen en esta ruta.
6. **Sin permiso.** Cualquier llamada que resuelva un álbum (`applyMedia` con un carrusel de álbum) puede lanzar `SecurityException`; sin capturar, en `viewModelScope.launch`, cierra la app. Captúrala y avisa con el texto que ya usan Inicio y Crear («Paper Cliff no puede ver tus fotos»).
7. **Accesibilidad.** Zonas táctiles de al menos 48 dp (amplía la zona de toque, no el dibujo); lo decorativo, mudo para TalkBack.
8. **Capturas.** `@GraphicsMode(NATIVE)` y `@Config(qualifiers = "w412dp-h892dp-xhdpi")`; si una comparación falla, se arregla la pantalla, nunca el umbral. Si necesitas una caja de línea fija (Robolectric no aplica `lineHeight = 1.em` por debajo de la altura natural), en sp con `roundToPx()`.

## Dispositivos

9. **Solo el emulador** para la comprobación a mano y cualquier prueba instrumentada: `ANDROID_SERIAL=emulator-5554` y `adb -s emulator-5554`. El teléfono del usuario puede estar conectado y no se toca, ni con órdenes de solo lectura. Para compartir una imagen desde Archivos en el emulador, súbela antes con `adb -s emulator-5554 push`.
