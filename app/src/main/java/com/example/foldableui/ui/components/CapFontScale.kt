package com.example.foldableui.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** For short labels in a place that cannot grow with them: beyond [most] times their usual size they stay as they are. */
@Composable
fun CapFontScale(most: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped =
        remember(density, most) { Density(density.density, density.fontScale.coerceAtMost(most)) }
    CompositionLocalProvider(LocalDensity provides capped, content = content)
}
