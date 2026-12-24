package com.example.foldableui.feature.rooms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.theme.Orime

/** What the controls take up under the house on a phone, dock included. The house gets the rest. */
private val ControlsHeight = 514.dp
private val houseShare = 0.36f..0.5f

/** A paper model of the house at night, and the switches of the room that is chosen in it. */
@Composable
fun RoomsScreen(rooms: RoomsState) {
    val night = HouseColors(Orime.sheet).night
    val height = LocalFold.current.window.height
    StatusBarOver(if (isPageFullWidth) night else null)
    FoldPages(
        first = { SheetPanel({ night }, creases = Creases.Fan) { HousePage(rooms) } },
        second = { ControlsPage(rooms) },
        share = (1f - ControlsHeight / height).coerceIn(houseShare),
    )
}

/** The numbers lie over the empty corner of the picture, so that the house can be as large as possible. */
@Composable
private fun HousePage(rooms: RoomsState) {
    val isTall = !isPageFullWidth
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier
            .fillMaxSize()
            .pagePadding(vertical = if (isTall) PageMargin else 14.dp)) {
            Night(Modifier.fillMaxSize())
            val numbers = (if (isTall) 58.dp else 42.dp) * LocalDensity.current.fontScale
            HousePicture(
                rooms,
                Modifier
                    .fillMaxSize()
                    .padding(top = numbers, bottom = if (isTall) 70.dp else 0.dp)
            )
            Column(Modifier.unfoldIn(1)) {
                Replacing(rooms.lamps) {
                    FittingText(
                        it,
                        if (isTall) Orime.type.display.copy(fontSize = 32.sp) else Orime.type.title,
                        maxLines = 1
                    )
                }
                Replacing(rooms.warmth) { FittingText(it, Orime.type.label, maxLines = 1) }
            }
            if (isTall) EverythingOffButton(
                rooms,
                Modifier
                    .align(Alignment.BottomCenter)
                    .unfoldIn(5)
            )
        }
    }
}

@Composable
private fun ControlsPage(rooms: RoomsState) = when {
    hasWidePages -> WideControlsPage(rooms)
    // Close enough together for all of it to lie on the lower half of a flip phone.
    isPageFullWidth -> Page(spacing = 8.dp, above = 12.dp) {
        RoomControls(rooms)
        EverythingOffButton(rooms, Modifier
            .padding(top = 6.dp)
            .unfoldIn(5))
    }

    else -> Page(spacing = 12.dp) {
        RoomControls(rooms)
        AllLamps(rooms, Modifier
            .padding(top = 18.dp)
            .unfoldIn(5))
    }
}

@Composable
private fun RoomControls(rooms: RoomsState) {
    RoomTitle(rooms, Modifier.unfoldIn(2))
    LampControl(rooms, Modifier.unfoldIn(3))
    HeaterControl(rooms, Modifier.unfoldIn(4))
}

@Composable
private fun WideControlsPage(rooms: RoomsState) = WideColumns(
    first = {
        Page {
            RoomTitle(rooms, Modifier.unfoldIn(2))
            LampControl(rooms, Modifier.unfoldIn(3))
            EverythingOffButton(rooms, Modifier.unfoldIn(4))
        }
    },
    second = { Page { HeaterControl(rooms, Modifier.unfoldIn(4)) } },
)
