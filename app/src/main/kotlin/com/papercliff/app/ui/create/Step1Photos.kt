package com.papercliff.app.ui.create

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.papercliff.app.R
import com.papercliff.app.core.thousandsEs
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.ui.components.MediaImage
import com.papercliff.app.ui.components.PcChip
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.Pc

/** Paso 1. La cuadrícula es el contenedor que se desplaza (un álbum puede tener miles de fotos): el resto va en elementos de ancho completo. */
@Composable
internal fun Step1Photos(ui: CreateUi, a: CreateActions, partialNotice: String?) {
    val c = Pc.colors
    val full = GridItemSpan(3)
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(span = { full }) { Column(Modifier.padding(bottom = 10.dp)) { StepHeader(ui) } }
        // Al editar, la cuadrícula es la lista del carrusel: no hay álbumes que elegir.
        if (!ui.editing) {
            item(span = { full }) {
                LazyRow(Modifier.bleed(20), horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
                    items(ui.albums.size) { i ->
                        val al = ui.albums[i]
                        PcChip(al.name, al.ref == ui.album, { a.onPickAlbum(al.ref) }, trailing = thousandsEs(al.count))
                    }
                }
            }
            item(span = { full }) {
                // 4 dp de relleno dan los 48 dp de zona táctil; los márgenes de alrededor lo compensan.
                Box(Modifier.padding(top = 0.dp, bottom = 6.dp)) {
                    SwitchRow(
                        stringResource(R.string.create_whole_album), stringResource(R.string.create_whole_album_desc), ui.wholeAlbum, a.onToggleWholeAlbum,
                        padding = 4.dp, divider = false, titleSize = 15f,
                    )
                }
            }
        }
        partialNotice?.let {
            item(span = { full }) {
                BasicText(
                    it, Modifier.fillMaxWidth().padding(bottom = 10.dp).background(c.surf2, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                    style = sg(13f, color = c.ink2, lineHeight = 1.35.em),
                )
            }
        }
        itemsIndexed(ui.grid, key = { _, m -> m.value }) { i, m ->
            val pos = ui.selection.indexOf(m)
            Photo(m, i + 1, pos, onClick = { a.onToggle(m) })
        }
    }
}

/** Anula el relleno lateral del contenedor para que la fila llegue a los bordes de la pantalla. */
private fun Modifier.bleed(dp: Int) = layout { m, constraints ->
    val px = dp.dp.roundToPx()
    val p = m.measure(constraints.copy(maxWidth = constraints.maxWidth + 2 * px))
    layout(constraints.maxWidth, p.height) { p.place(-px, 0) }
}

@Composable
private fun Photo(m: MediaKey, number: Int, pos: Int, onClick: () -> Unit) {
    val c = Pc.colors
    val on = pos >= 0
    val scale by animateFloatAsState(if (on) .92f else 1f, tween(180), label = "escala")
    val description = if (on) stringResource(R.string.create_photo_selected_cd, number, pos + 1) else stringResource(R.string.create_photo_cd, number)
    Box(
        Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(10.dp)).background(c.accSoft)
            .toggleable(on, role = Role.Checkbox, onValueChange = { onClick() })
            .semantics { contentDescription = description },
    ) {
        MediaImage(m, Modifier.fillMaxSize().scale(scale).clip(RoundedCornerShape(8.dp)))
        if (on) Box(Modifier.fillMaxSize().border(3.dp, c.acc, RoundedCornerShape(10.dp)))
        // El número ya va en la descripción de la foto: la insignia es solo visual.
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 7.dp).size(24.dp)
                .then(if (on) Modifier.background(c.acc, CircleShape) else Modifier.background(Color(0x2E000000), CircleShape).border(1.5.dp, Color(0xF2FFFFFF), CircleShape))
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) { if (on) BasicText((pos + 1).toString(), style = sg(12f, FontWeight.SemiBold, c.onAcc)) }
    }
}
