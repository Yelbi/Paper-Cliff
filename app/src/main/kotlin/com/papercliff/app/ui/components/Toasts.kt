package com.papercliff.app.ui.components

import android.content.res.Resources
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.delay
import com.papercliff.app.R
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

class ToastState {
    // El contador hace que repetir el mismo texto reinicie los 2,6 s.
    internal var current by mutableStateOf<Pair<Int, String>?>(null)
    private var n = 0
    fun show(text: String) { current = ++n to text }
}

/**
 * Para los `launch` de los ViewModel: un fallo inesperado (la base de datos, un repositorio) se anota y sale el aviso
 * genérico en [toasts], en vez de cerrar el proceso, que es también el del fondo. Los avisos propios (sin permiso de
 * fotos) se atrapan antes, dentro de cada acción; la cancelación nunca llega aquí.
 */
fun errorToasts(toasts: SendChannel<String>, res: Resources) = CoroutineExceptionHandler { _, e ->
    Log.w("PaperCliff", "Fallo inesperado en una pantalla", e)
    toasts.trySend(res.getString(R.string.toast_error))
}

/** Los avisos de la app: los crea `PaperCliffRoot` y cualquier pantalla puede mostrar uno. */
val LocalToasts = staticCompositionLocalOf { ToastState() }

/** Prototipo: 16 de margen lateral, relleno 14/16, radio 16, `ink` sobre `bg`, 14 sp; dura 2,6 s. */
@Composable
fun ToastHost(state: ToastState, bottom: Dp) {
    val cur = state.current
    LaunchedEffect(cur) { if (cur != null) { delay(2600); state.current = null } }
    if (cur == null) return
    val c = Pc.colors
    Box(Modifier.fillMaxSize().padding(bottom = bottom, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .background(c.ink, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PcIcon("check_circle", size = 20.sp, filled = true, color = c.bg)
            BasicText(cur.second, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 14.sp, lineHeight = 1.35.em, color = c.bg))
        }
    }
}
