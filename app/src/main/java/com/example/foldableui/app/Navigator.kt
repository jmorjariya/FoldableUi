package com.example.foldableui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** The pile of open screens. Today lies at the bottom once the day has started. */
@Stable
class Navigator(start: List<Destination>) {

    var backStack by mutableStateOf(start)
        private set

    /** True when the last move uncovered a screen instead of laying a new one on top. */
    var isReturning by mutableStateOf(false)
        private set

    val current: Destination get() = backStack.last()

    fun open(destination: Destination) {
        if (destination == current) return
        isReturning = destination in backStack
        backStack = when (destination) {
            in backStack -> backStack.takeWhile { it != destination } + destination
            Destination.Today -> listOf(Destination.Today)
            in Destination.docked -> listOf(Destination.Today, destination)
            else -> backStack + destination
        }
    }

    fun back() {
        if (backStack.size == 1) return
        isReturning = true
        backStack = backStack.dropLast(1)
    }

    companion object {
        val Saver: Saver<Navigator, *> = listSaver(
            save = { navigator -> navigator.backStack.map { it.name } },
            restore = { names -> Navigator(names.map(Destination::valueOf)) },
        )
    }
}

@Composable
fun rememberNavigator(start: List<Destination>): Navigator =
    rememberSaveable(saver = Navigator.Saver) { Navigator(start) }
