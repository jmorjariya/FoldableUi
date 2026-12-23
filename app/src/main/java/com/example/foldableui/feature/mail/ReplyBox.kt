package com.example.foldableui.feature.mail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.ActionPhase
import com.example.foldableui.ui.components.ButtonTone
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PaperField
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.PageMargin

private val suggestions = listOf("On my way", "See you there", "Thank you")

/** Always there and always the same size, whether empty, being written in, or on its way. */
@Composable
internal fun ReplyBox(reply: Reply, onSend: () -> Unit, modifier: Modifier) {
    val isIdle = reply.sending.phase == ActionPhase.Idle
    Column(
        modifier
            .fillMaxWidth()
            .padding(bottom = LocalPage.current.bottom + 12.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PageMargin), Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { suggestion ->
                PaperButton(
                    text = suggestion,
                    onClick = { reply.draft.setTextAndPlaceCursorAtEnd(suggestion) },
                    tone = ButtonTone.Back,
                    enabled = isIdle,
                )
            }
        }
        Row(Modifier.padding(horizontal = PageMargin), Arrangement.spacedBy(10.dp), Alignment.Bottom) {
            PaperField(reply.draft, "Write back", Modifier.weight(1f), lines = 2)
            PaperButton(
                text = "Send",
                onClick = onSend,
                phase = reply.sending.phase,
                icon = R.drawable.ic_send,
                enabled = !isIdle || reply.draft.text.isNotBlank(),
            )
        }
    }
}
