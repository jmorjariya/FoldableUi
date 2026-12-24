package com.example.foldableui.feature.atlas

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.app.StatusBarOver
import com.example.foldableui.ui.components.PaperIconToggle
import com.example.foldableui.ui.components.RoomFor
import com.example.foldableui.ui.components.SheetPanel
import com.example.foldableui.ui.components.isPageFullWidth
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.LocalPage
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.PageMargin
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** What the timetable takes up under the map on a phone, dock included. The map gets the rest. */
private val TimetableHeight = 446.dp
private val mapShare = 0.42f..0.56f

private const val LEG_MILLIS = 1_200
private const val FURTHER_LEG_MILLIS = 420
private const val LONGEST_MILLIS = 2_600

/** The map has to be open before the boat can leave. */
private const val OPENING_MILLIS = 560
private const val STAY_MILLIS = 900L

/** Today's way through the city, on a map and as a timetable. */
@Composable
fun AtlasScreen(atlas: AtlasState) {
    val sheet = Orime.sheet
    val colors = remember(sheet) { MapColors(sheet) }
    val height = LocalFold.current.window.height
    Sailing(atlas)
    StatusBarOver(if (isPageFullWidth) colors.land else null)
    FoldPages(
        first = { SheetPanel({ colors.desk }) { MapPicture(atlas, Modifier.fillMaxSize()) } },
        second = { TimetablePage(atlas) },
        share = (1f - TimetableHeight / height).coerceIn(mapShare),
    )
}

/** Takes the boat to the chosen stop, the camera to its aim, and both through the whole day on a tour. */
@Composable
private fun Sailing(atlas: AtlasState) {
    LaunchedEffect(atlas.chosen) {
        val legs = abs(atlas.chosen - atlas.boat)
        val millis = (LEG_MILLIS + (legs - 1f).coerceAtLeast(0f) * FURTHER_LEG_MILLIS).toInt()
            .coerceAtMost(LONGEST_MILLIS)
        val wait = if (atlas.hasSailed) 0 else OPENING_MILLIS
        atlas.hasSailed = true
        if (legs > 0f) animate(
            atlas.boat,
            atlas.chosen.toFloat(),
            0f,
            tween(millis, wait, EaseInOutCubic)
        ) { value, _ -> atlas.boat = value }
    }
    LaunchedEffect(atlas.turns) {
        if (atlas.arrival < 1f) animate(
            atlas.arrival,
            1f,
            0f,
            Motion.glide()
        ) { value, _ -> atlas.arrival = value }
    }
    LaunchedEffect(atlas.isTouring) {
        if (!atlas.isTouring) return@LaunchedEffect
        try {
            atlas.tour()
        } finally {
            atlas.isTouring = false
        }
    }
}

private suspend fun AtlasState.tour() = route.stops.indices.forEach { stop ->
    sailTo(stop)
    snapshotFlow { boat }.first { it == stop.toFloat() }
    delay(STAY_MILLIS)
}

@Composable
private fun TimetablePage(atlas: AtlasState) {
    if (hasWidePages) {
        WideColumns(
            first = {
                Page {
                    Heading(atlas)
                    Note(atlas)
                }
            },
            second = { ScrollingTimetable(atlas) },
        )
    } else {
        val insets = LocalPage.current
        Column {
            CompositionLocalProvider(LocalPage provides insets.copy(bottom = 0.dp)) {
                Column(
                    Modifier
                        .pagePadding(vertical = 0.dp)
                        .padding(top = PageMargin),
                    Arrangement.spacedBy(10.dp)
                ) {
                    Heading(atlas)
                    if (!isPageFullWidth) Note(atlas)
                }
            }
            CompositionLocalProvider(LocalPage provides insets.copy(top = 0.dp)) {
                ScrollingTimetable(
                    atlas
                )
            }
        }
    }
}

@Composable
private fun ScrollingTimetable(atlas: AtlasState) {
    val scroll = rememberScrollState()
    Page(scroll = scroll) { Timetable(atlas, scroll) }
}

/** What the plan says about the chosen stop, where there is room for it. */
@Composable
private fun Note(atlas: AtlasState) {
    val notes = atlas.route.stops.map {
        it.event?.note ?: "The house is quiet, and the first train leaves soon."
    }
    Box(Modifier
        .fillMaxWidth()
        .unfoldIn(2)) {
        ChangingLine(
            notes,
            atlas.chosen,
            Orime.type.body,
            Orime.sheet.onGround
        )
    }
}

/** One of several [texts], in the space that the longest of them needs. */
@Composable
private fun ChangingLine(
    texts: List<String>,
    shown: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    RoomFor(texts, style) {
        Replacing(texts[shown]) { Text(it, modifier, color = color, style = style) }
    }
}

/** What to do about the chosen stop, and a button that goes through all of them. */
@Composable
private fun Heading(atlas: AtlasState, modifier: Modifier = Modifier) {
    val stops = atlas.route.stops.indices
    Row(
        modifier
            .fillMaxWidth()
            .unfoldIn(1),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            ChangingLine(
                stops.map(atlas::headline),
                atlas.chosen,
                Orime.type.title,
                Orime.sheet.onGround,
                Modifier.semantics { heading() })
            ChangingLine(
                stops.map(atlas::detail),
                atlas.chosen,
                Orime.type.label,
                Orime.sheet.onGroundSoft
            )
        }
        PaperIconToggle(
            checked = atlas.isTouring,
            onCheckedChange = { atlas.isTouring = it },
            icon = R.drawable.ic_play_arrow_fill,
            checkedIcon = R.drawable.ic_pause_fill,
            label = "Follow the day",
            container = Orime.sheet.front,
            tint = Orime.sheet.onFront,
            checkedTint = Orime.sheet.onFront,
        )
    }
}
