package com.papercliff.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.papercliff.app.R
import com.papercliff.app.ui.theme.Pc

/** Sin soporte de fondos animados: no hay salida, solo el botón atrás del sistema cierra la app. */
@Composable
fun IncompatibleScreen() {
    val c = Pc.colors
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(stringResource(R.string.incompatible_title), style = sg(28f, FontWeight.Medium, c.ink, -.04f, 1.1.em).copy(textAlign = TextAlign.Center))
        BasicText(stringResource(R.string.incompatible_body), style = sg(16f, color = c.ink2, lineHeight = 1.45.em).copy(textAlign = TextAlign.Center))
    }
}
