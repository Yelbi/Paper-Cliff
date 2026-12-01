package com.papercliff.app.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

@Composable
fun StartScreen(onBack: () -> Unit, onPhotos: () -> Unit, onSkip: () -> Unit) {
    val c = Pc.colors
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Box(Modifier.weight(1f))
            StepCounter(stringResource(R.string.step_3))
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = bottomPad(34.dp))) {
            OnbTitle(stringResource(R.string.start_title))
            OnbBody(stringResource(R.string.start_body), Modifier.padding(top = 12.dp))
            Row(
                Modifier.padding(top = 26.dp).fillMaxWidth()
                    .background(c.surf, RoundedCornerShape(20.dp)).border(1.dp, c.line, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button, onClick = onPhotos)
                    .padding(start = 12.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(R.drawable.img_1036), contentDescription = null,
                    Modifier.size(68.dp, 96.dp).clip(RoundedCornerShape(12.dp)).background(c.surf2), contentScale = ContentScale.Crop,
                )
                Column(Modifier.weight(1f)) {
                    BasicText(stringResource(R.string.start_photos_title), style = sg(18f, FontWeight.SemiBold, c.ink, -.015f))
                    BasicText(stringResource(R.string.start_photos_desc), Modifier.padding(top = 4.dp), style = sg(14f, color = c.ink2, lineHeight = 1.4.em, lineBreak = LineBreak.Paragraph))
                }
                PcIcon("arrow_forward", size = 22.sp, color = c.ink)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(52.dp).clickable(role = Role.Button, onClick = onSkip), contentAlignment = Alignment.Center) {
                BasicText(stringResource(R.string.start_skip), style = sg(15f, FontWeight.Medium, c.ink2).copy(textAlign = TextAlign.Center))
            }
        }
        }
    }
}
