package com.papercliff.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import com.papercliff.app.R
import com.papercliff.app.ui.onboarding.BackButton
import com.papercliff.app.ui.onboarding.bottomPad
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Credit(val name: Int, val license: Int, val file: String)

private const val OFL_SG = "space-grotesk-OFL.txt"
private const val OFL_JB = "jetbrains-mono-OFL.txt"
private const val APACHE = "material-symbols-APACHE-2.0.txt"

private val Groups: List<Pair<Int, List<Credit>>> = listOf(
    R.string.credits_fonts to listOf(
        Credit(R.string.credits_space_grotesk, R.string.credits_space_grotesk_lic, OFL_SG),
        Credit(R.string.credits_jetbrains_mono, R.string.credits_jetbrains_mono_lic, OFL_JB),
    ),
    R.string.credits_icons to listOf(Credit(R.string.credits_material_symbols, R.string.credits_apache, APACHE)),
    R.string.credits_libs to listOf(
        Credit(R.string.credits_androidx, R.string.credits_apache, APACHE),
        Credit(R.string.credits_kotlin, R.string.credits_apache, APACHE),
        Credit(R.string.credits_coil, R.string.credits_apache, APACHE),
    ),
)

/** Créditos y licencias: cada fila abre su texto de `assets/licencias/`. Atrás cierra el texto y, luego, Créditos. */
@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val all = remember { Groups.flatMap { it.second } }
    BackHandler(enabled = open != null) { open = null }
    val credit = open?.let { all[it] }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 12.dp, end = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton { if (open != null) open = null else onBack() }
            BasicText(
                stringResource(credit?.name ?: R.string.credits_title), Modifier.weight(1f),
                style = sg(21f, FontWeight.SemiBold, Pc.colors.ink, -.035f),
            )
        }
        if (credit == null) CreditList(all) { open = it } else LicenseText(credit, readAsset = { f ->
            withContext(Dispatchers.IO) { runCatching { context.assets.open("licencias/$f").bufferedReader().use { it.readText() } }.getOrNull() }
        })
    }
}

@Composable
private fun CreditList(all: List<Credit>, onOpen: (Int) -> Unit) {
    val c = Pc.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomPad(24.dp))) {
        var i = 0
        Groups.forEach { (title, items) ->
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)) { MonoLabel(stringResource(title)) }
            items.forEach {
                val index = i++
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { onOpen(index) }.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        BasicText(stringResource(it.name), style = sg(16f, FontWeight.SemiBold, c.ink))
                        BasicText(stringResource(it.license), Modifier.padding(top = 2.dp), style = sg(13f, color = c.ink2))
                    }
                    PcIcon("chevron_right", size = 22.sp, color = c.ink2)
                }
                Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(1.dp).background(c.line))
            }
        }
    }
}

/** El texto se lee fuera del hilo principal; si el archivo falta, un aviso en su lugar. */
@Composable
private fun LicenseText(credit: Credit, readAsset: suspend (String) -> String?) {
    var text by remember(credit.file) { mutableStateOf<String?>(null) }
    LaunchedEffect(credit.file) { text = readAsset(credit.file) ?: "" }
    val body = text
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = bottomPad(24.dp))) {
        BasicText(
            if (body == "") stringResource(R.string.credits_error) else body.orEmpty(),
            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, lineHeight = 1.5.em, color = Pc.colors.ink2),
        )
    }
}
