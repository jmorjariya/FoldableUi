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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.foldableui.feature.atlas.AtlasScreen
import com.example.foldableui.feature.calendar.CalendarScreen
import com.example.foldableui.feature.kirigami.KirigamiScreen
import com.example.foldableui.feature.kitchen.KitchenScreen
import com.example.foldableui.feature.mail.MailScreen
import com.example.foldableui.feature.move.MoveScreen
import com.example.foldableui.feature.music.MusicScreen
import com.example.foldableui.feature.reader.ReaderScreen
import com.example.foldableui.feature.rooms.RoomsScreen
import com.example.foldableui.feature.today.TodayScreen
import com.example.foldableui.feature.wallet.WalletScreen
import com.example.foldableui.feature.weather.WeatherScreen
import com.example.foldableui.feature.welcome.WelcomeScreen
import com.example.foldableui.ui.fold.FoldEnvironment
import com.example.foldableui.ui.fold.Hinge
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.currentHinge
import com.example.foldableui.ui.fold.foldEnvironment
import com.example.foldableui.ui.motion.FoldSwapHost
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.rememberFoldSwap
import com.example.foldableui.ui.theme.CLOSED_WIDTH
import com.example.foldableui.ui.theme.OPEN_WIDTH
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import kotlinx.coroutines.launch

@Composable
fun OrimeApp(
    start: List<Destination> = listOf(Destination.Welcome),
    hinge: Hinge? = currentHinge(),
    model: OrimeViewModel = viewModel { OrimeViewModel(createSavedStateHandle()) },
) {
    // English, on paper that is read from left to right: pages, tabs and digits keep that order on every device.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Shell(
            start,
            hinge,
            model
        )
    }
}

@Composable
private fun Shell(start: List<Destination>, hinge: Hinge?, model: OrimeViewModel) {
    val navigator = rememberNavigator(start)
    val systemDark = isSystemInDarkTheme()
    var darkChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isDark = darkChoice ?: systemDark
    val swap = rememberFoldSwap()
    val scope = rememberCoroutineScope()
    val refold = { change: () -> Unit -> scope.launch { swap.change(change) }; Unit }
    val controls =
        ShellControls(navigator, isDark, { dark -> refold { darkChoice = dark } }, refold)
    RunningClocks(model)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val window = DpSize(maxWidth, maxHeight)
        val insets = systemInsets()
        val withDock = foldEnvironment(window, hinge, hasDock = true, insets)
        val typeWidth = if (withDock.spread is Spread.Facing) OPEN_WIDTH else CLOSED_WIDTH
        val displayWidth by animateIntAsState(typeWidth, Motion.settle(), label = "type width")
        val foldFor = { destination: Destination ->
            if (destination.isImmersive) foldEnvironment(
                window,
                hinge,
                hasDock = false,
                insets
            ) else withDock
        }
        OrimeTheme(dark = isDark, displayWidth = displayWidth) {
            FoldSwapHost(swap, withDock.crease()) {
                Screens(controls, model, foldFor)
                Dock(navigator.current, withDock, insets, navigator::open)
            }
        }
    }
}

/** What a screen may ask of the app around it. [refold] applies a change under a picture of the old look, which then folds away. */
private class ShellControls(
    val navigator: Navigator,
    val isDark: Boolean,
    val setDark: (Boolean) -> Unit,
    val refold: (change: () -> Unit) -> Unit,
)

/** The pile of open screens. [foldFor] describes the device as each of them sees it. */
@Composable
private fun Screens(
    controls: ShellControls,
    model: OrimeViewModel,
    foldFor: (Destination) -> FoldEnvironment
) {
    val navigator = controls.navigator
    // Entries are built once and kept, so an open screen has to look these up again each time they change.
    val latestControls by rememberUpdatedState(controls)
    val latestFold by rememberUpdatedState(foldFor)
    NavDisplay(
        backStack = navigator.backStack,
        modifier = Modifier
            .fillMaxSize()
            .background(Orime.paper.desk),
        onBack = navigator::back,
        transitionSpec = { layered() },
        popTransitionSpec = { layered() },
        predictivePopTransitionSpec = { layered() },
    ) { destination ->
        NavEntry(destination, contentKey = destination.name) {
            val sheet =
                if (destination == Destination.Kirigami) model.kirigami.sheet else destination.sheet
            ScreenFrame(
                destination,
                navigator,
                latestFold(destination),
                sheet
            ) { Screen(destination, latestControls, model) }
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
private fun Screen(destination: Destination, controls: ShellControls, model: OrimeViewModel) {
    val navigator = controls.navigator
    when (destination) {
        Destination.Welcome -> WelcomeScreen(onStart = { navigator.open(Destination.Today) })
        Destination.Pack -> PackScreen(navigator::open)
        Destination.Today ->
            TodayScreen(
                model.agenda,
                model.glance,
                controls.isDark,
                controls.setDark,
                navigator::open
            ) { model.music.isPlaying = it }

        Destination.Music -> MusicScreen(model.music)
        Destination.Calendar -> CalendarScreen(model.calendar)
        Destination.Wallet -> WalletScreen(model.wallet)
        Destination.Rooms -> RoomsScreen(model.rooms)
        Destination.Kitchen -> KitchenScreen(model.kitchen)
        Destination.Kirigami -> KirigamiScreen(model.kirigami) { sheet ->
            controls.refold {
                model.kirigami.sheet = sheet
            }
        }

        Destination.Atlas -> AtlasScreen(model.atlas)
        Destination.Weather -> WeatherScreen(model.weather)
        Destination.Mail -> MailScreen(model.mail)
        Destination.Reader -> ReaderScreen(model.reader, navigator::back)
        Destination.Move -> MoveScreen(model.move)
    }
}
