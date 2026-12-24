package com.example.foldableui.app

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.example.foldableui.ui.fold.DockSide
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.RailWidth
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.motion.Crease
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.ScreenEntrance
import com.example.foldableui.ui.motion.coveredBy
import com.example.foldableui.ui.motion.openFromCrease
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.PaperColors
import com.example.foldableui.ui.theme.Sheet
import com.example.foldableui.ui.theme.SheetColors
import com.example.foldableui.ui.theme.colors

private const val CLOSE_MILLIS = 420

/** Puts a screen on its [sheet] of paper, tells it where the crease is, and opens and closes it. */
@Composable
fun ScreenFrame(
    destination: Destination,
    navigator: Navigator,
    fold: FoldEnvironment,
    sheet: Sheet = destination.sheet,
    content: @Composable () -> Unit,
) {
    val paper = Orime.paper
    val colors = remember(destination, paper, sheet) { destination.colors(paper, sheet) }
    val transition = LocalNavAnimatedContentScope.current.transition
    val open = transition.openness(destination, navigator)
    val cover = transition.cover(destination, navigator)
    OnSheet(colors) {
        CompositionLocalProvider(LocalFold provides fold, LocalPage provides fold.insets) {
            Box(
                Modifier
                    .fillMaxSize()
                    .deafWhile { navigator.current != destination }
                    .openFromCrease(fold.crease(), colors.shadow) { open.value }
                    .coveredBy(colors.shadow) { cover.value }
                    .background(colors.ground)
                    .padding(start = if (fold.dock == DockSide.Start) RailWidth else 0.dp)
                    .semantics { paneTitle = destination.title },
            ) {
                SystemBarIcons(
                    isInFront = navigator.current == destination,
                    colors.ground
                ) { ScreenEntrance(content) }
            }
        }
    }
}

/** A sheet that is folding shut, or being covered, no longer takes touches: a second tap on Back has to go nowhere. */
private fun Modifier.deafWhile(isAway: () -> Boolean): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (isAway()) event.changes.forEach { it.consume() }
        }
    }
}

/** The screen's sheet the way it lies on the desk. */
internal fun Destination.colors(paper: PaperColors, sheet: Sheet = this.sheet): SheetColors {
    val colors = sheet.colors(paper.isDark)
    return when {
        isOnDesk -> colors.onDesk(paper)
        isColourSideUp -> colors.colourSideUp()
        else -> colors
    }
}

/** A screen folds and unfolds only while it is the top sheet; one underneath lies still. */
@Composable
private fun Transition<EnterExitState>.openness(
    destination: Destination,
    navigator: Navigator
): State<Float> =
    animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.PostExit) {
                tween(CLOSE_MILLIS, easing = FastOutSlowInEasing)
            } else {
                tween(Motion.UNFOLD_MILLIS, easing = Motion.Unfold)
            }
        },
        label = "openness",
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> if (navigator.isLaidOnTop(destination)) 0f else 1f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> if (navigator.isTakenAway(destination)) 0f else 1f
        }
    }

@Composable
private fun Transition<EnterExitState>.cover(
    destination: Destination,
    navigator: Navigator
): State<Float> =
    animateFloat(transitionSpec = { tween(CLOSE_MILLIS) }, label = "cover") { state ->
        when (state) {
            EnterExitState.PreEnter -> if (navigator.isLaidOnTop(destination)) 0f else 1f
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (navigator.isTakenAway(destination)) 0f else 1f
        }
    }

private fun Navigator.isLaidOnTop(destination: Destination) = current == destination && !isReturning

/** While a back gesture is still being dragged the screen leaving is still the current one. */
private fun Navigator.isTakenAway(destination: Destination) = current == destination || isReturning

internal fun FoldEnvironment.crease(): Crease = when (spread) {
    is Spread.Facing -> {
        val rail = if (dock == DockSide.Start) RailWidth else 0.dp
        Crease((spread.first + rail + spread.gutter / 2) / window.width, isVertical = true)
    }

    is Spread.Stacked -> Crease(
        (spread.first + spread.gutter / 2) / window.height,
        isVertical = false
    )

    Spread.Single -> Crease(position = 0.5f, isVertical = false)
}

/** What lies behind the system bars where that is not the ground of the screen. */
@Immutable
private data class BehindBars(val status: Color? = null, val navigation: Color? = null)

private val LocalBehindBars = compositionLocalOf<(BehindBars) -> Unit> { {} }
private const val LIGHT_GROUND = 0.36f

/** Keeps the clock and the navigation buttons readable over whatever the screen in front shows behind them. */
@Composable
private fun SystemBarIcons(isInFront: Boolean, ground: Color, content: @Composable () -> Unit) {
    var behind by remember { mutableStateOf(BehindBars()) }
    val isLightAbove = (behind.status ?: ground).luminance() > LIGHT_GROUND
    val isLightBelow = (behind.navigation ?: ground).luminance() > LIGHT_GROUND
    val window = LocalActivity.current?.window
    val view = LocalView.current
    // Each time the device folds or turns the activity brings back icons of its own choice.
    val configuration = LocalConfiguration.current
    LaunchedEffect(isInFront, isLightAbove, isLightBelow, window, configuration) {
        if (!isInFront || window == null) return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = isLightAbove
        bars.isAppearanceLightNavigationBars = isLightBelow
    }
    CompositionLocalProvider(LocalBehindBars provides { behind = it }, content = content)
}

/**
 * Called by a screen whose own artwork, in [color], runs up under the status bar, or whose [navigationBar]
 * lies over some too. Null hands it back.
 */
@Composable
fun StatusBarOver(color: Color?, navigationBar: Color? = null) {
    val report = LocalBehindBars.current
    LaunchedEffect(color, navigationBar) { report(BehindBars(color, navigationBar)) }
}
