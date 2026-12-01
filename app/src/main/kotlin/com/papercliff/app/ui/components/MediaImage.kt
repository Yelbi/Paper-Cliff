package com.papercliff.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.rememberAsyncImagePainter
import com.papercliff.app.domain.MediaKey

/** Cómo se dibuja una foto. En la app es Coil; las pruebas lo sustituyen (p. ej. `demo:<id>` desde recursos). */
val LocalMediaPainter = staticCompositionLocalOf<@Composable (MediaKey) -> Painter> {
    { key -> rememberAsyncImagePainter(key.value) }
}

@Composable
fun MediaImage(media: MediaKey, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    Image(LocalMediaPainter.current(media), contentDescription = null, modifier = modifier, contentScale = contentScale)
}
