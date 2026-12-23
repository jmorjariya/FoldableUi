package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.theme.Orime

/** What a page is called and, underneath, the one thing worth knowing about it right now. */
@Composable
fun PageTitle(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier, Arrangement.spacedBy(2.dp)) {
        FittingText(title, Orime.type.display, Modifier.semantics { heading() })
        Text(detail, style = Orime.type.body, color = Orime.sheet.onGroundSoft)
    }
}
