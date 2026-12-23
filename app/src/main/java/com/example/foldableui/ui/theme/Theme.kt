package com.example.foldableui.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.foldableui.ui.motion.CreaseIndication

private val LocalPaper = staticCompositionLocalOf { LightPaper }
private val LocalSheet = staticCompositionLocalOf { Sheet.Vermilion.colors(dark = false) }
private val LocalType = staticCompositionLocalOf { orimeType() }

/** Access to the current desk, sheet and type, in the same way as [MaterialTheme]. */
object Orime {
    val paper: PaperColors @Composable @ReadOnlyComposable get() = LocalPaper.current
    val sheet: SheetColors @Composable @ReadOnlyComposable get() = LocalSheet.current
    val type: OrimeType @Composable @ReadOnlyComposable get() = LocalType.current
}

@Composable
fun OrimeTheme(
    dark: Boolean = isSystemInDarkTheme(),
    displayWidth: Int = CLOSED_WIDTH,
    content: @Composable () -> Unit,
) {
    val paper = if (dark) DarkPaper else LightPaper
    val type = remember(displayWidth) { orimeType(displayWidth) }
    CompositionLocalProvider(LocalPaper provides paper, LocalType provides type) {
        OnSheet(remember(paper) { Sheet.Vermilion.colors(dark).onDesk(paper) }, content)
    }
}

/** Everything inside is printed on [colors]: Orime parts and Material parts alike. */
@Composable
fun OnSheet(colors: SheetColors, content: @Composable () -> Unit) {
    val scheme = remember(colors) { colors.toMaterial() }
    val type = Orime.type
    MaterialTheme(colorScheme = scheme, typography = remember(type) { type.toMaterial() }) {
        CompositionLocalProvider(
            LocalSheet provides colors,
            LocalContentColor provides colors.onGround,
            LocalIndication provides CreaseIndication,
            content = content,
        )
    }
}

private fun SheetColors.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = front,
        onPrimary = onFront,
        secondary = back,
        onSecondary = onBack,
        background = ground,
        onBackground = onGround,
        surface = raised,
        onSurface = onGround,
        onSurfaceVariant = onGroundSoft,
        outline = line,
    )
}

private fun OrimeType.toMaterial() = Typography(
    displayLarge = hero,
    displayMedium = display,
    titleLarge = title,
    titleMedium = heading,
    bodyLarge = body,
    bodyMedium = label,
    labelLarge = label,
    labelMedium = small,
)
