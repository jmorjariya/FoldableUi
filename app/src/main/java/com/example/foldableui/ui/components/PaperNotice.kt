package com.example.foldableui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.ControlShape
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.delay

private const val NOTICE_MILLIS = 6000L
private const val EDGE_ON = 90f

/** A slip of paper that folds up over the page with [text] and one thing to do about it. Null folds it away. */
@Composable
fun PaperNotice(text: String?, action: String, onAction: () -> Unit, onGone: () -> Unit, modifier: Modifier = Modifier) {
    val fold by animateFloatAsState(if (text != null) 1f else 0f, Motion.settle(), label = "notice")
    val isVisible by remember { derivedStateOf { fold > 0.01f } }
    var shown by remember { mutableStateOf(text) }
    if (text != null && text != shown) shown = text
    LaunchedEffect(text) {
        if (text == null) return@LaunchedEffect
        delay(NOTICE_MILLIS)
        onGone()
    }
    if (!isVisible) return
    val sheet = Orime.sheet
    Row(
        modifier
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                rotationX = EDGE_ON * (1f - fold)
            }
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clip(ControlShape)
            .background(sheet.onGround)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(shown.orEmpty(), Modifier.weight(1f, fill = false), color = sheet.ground, style = Orime.type.label)
        Box(
            Modifier
                .clickable(role = Role.Button, onClick = onAction)
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(action, color = sheet.back, style = Orime.type.label)
        }
    }
}
