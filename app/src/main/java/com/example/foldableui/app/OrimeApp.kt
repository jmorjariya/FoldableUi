package com.example.foldableui.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.foldableui.feature.welcome.WelcomeScreen
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.Hinge
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.currentHinge
import com.example.foldableui.ui.fold.foldEnvironment
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.CLOSED_WIDTH
import com.example.foldableui.ui.theme.OPEN_WIDTH
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme

@Composable
fun OrimeApp(start: List<Destination> = listOf(Destination.Welcome), hinge: Hinge? = currentHinge()) {
    val navigator = rememberNavigator(start)
    val systemDark = isSystemInDarkTheme()
    var darkChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val window = DpSize(maxWidth, maxHeight)
        val insets = systemInsets()
        val withDock = foldEnvironment(window, hinge, hasDock = true, insets)
        val typeWidth = if (withDock.spread is Spread.Facing) OPEN_WIDTH else CLOSED_WIDTH
        val displayWidth by animateIntAsState(typeWidth, Motion.settle(), label = "type width")
        OrimeTheme(dark = darkChoice ?: systemDark, displayWidth = displayWidth) {
            Screens(navigator) { destination ->
                if (destination.isImmersive) foldEnvironment(window, hinge, hasDock = false, insets) else withDock
            }
            Dock(navigator.current, withDock.dock, insets, navigator::open)
        }
    }
}

/** The pile of open screens. [foldFor] describes the device as each of them sees it. */
@Composable
private fun Screens(navigator: Navigator, foldFor: (Destination) -> FoldEnvironment) {
    NavDisplay(
        backStack = navigator.backStack,
        modifier = Modifier.fillMaxSize().background(Orime.paper.desk),
        onBack = navigator::back,
        transitionSpec = { layered() },
        popTransitionSpec = { layered() },
        predictivePopTransitionSpec = { layered() },
    ) { destination ->
        NavEntry(destination, contentKey = destination.name) {
            ScreenFrame(destination, navigator, foldFor(destination)) { Screen(destination, navigator) }
        }
    }
}

/** Each screen animates itself; navigation only has to keep both in place until they have finished. */
private fun AnimatedContentTransitionScope<*>.layered(): ContentTransform =
    EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished

@Composable
private fun systemInsets(): PageInsets {
    val padding = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val direction = LocalLayoutDirection.current
    return PageInsets(
        start = padding.calculateStartPadding(direction),
        top = padding.calculateTopPadding(),
        end = padding.calculateEndPadding(direction),
        bottom = padding.calculateBottomPadding(),
    )
}

@Composable
private fun Screen(destination: Destination, navigator: Navigator) = when (destination) {
    Destination.Welcome -> WelcomeScreen(onStart = { navigator.open(Destination.Today) })
    Destination.Pack -> PackScreen(navigator::open)
    else -> BlankSheet(destination, navigator::back)
}
