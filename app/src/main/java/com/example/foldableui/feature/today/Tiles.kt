package com.example.foldableui.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.app.Destination
import com.example.foldableui.day.grouped
import com.example.foldableui.day.yen
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.Meter
import com.example.foldableui.ui.components.OpenableCard
import com.example.foldableui.ui.components.PaperIconToggle
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.rememberTurning
import com.example.foldableui.ui.motion.unfoldIn
import com.example.foldableui.ui.paper.Creases
import com.example.foldableui.ui.paper.FoldedPaper
import com.example.foldableui.ui.paper.creased
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.SheetColors
import com.example.foldableui.ui.theme.colors

private val Gap = 12.dp
private val LeastPageHeight = 640.dp
private val WideTilesHeight = 294.dp

/** Least row heights on a phone; on a page of their own the rows share the height in the same proportions. */
private enum class TileRow(val height: Dp) { Sky(196.dp), Letters(104.dp), Numbers(164.dp), Home(164.dp) }

/** The tiles on a page of their own: they fill it exactly, or scroll when it is too short for that. */
@Composable
internal fun TilePage(glance: Glance, onOpen: (Destination) -> Unit, onPlay: (Boolean) -> Unit) {
    val leastHeight = LeastPageHeight * LocalDensity.current.fontScale
    val isWide = hasWidePages
    BoxWithConstraints(Modifier.fillMaxSize()) {
        when {
            isWide -> Page { WideTiles(glance, onOpen, onPlay) }
            maxHeight < leastHeight -> Page { Tiles(glance, onOpen, onPlay) }
            else -> Column(Modifier
                .fillMaxSize()
                .pagePadding(), Arrangement.spacedBy(Gap)) {
                UpperTiles(glance, onOpen, onPlay) { row -> Modifier.weight(row.height.value) }
                LowerTiles(glance, onOpen) { row -> Modifier.weight(row.height.value) }
            }
        }
    }
}

@Composable
internal fun Tiles(glance: Glance, onOpen: (Destination) -> Unit, onPlay: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap)) {
        UpperTiles(glance, onOpen, onPlay) { row ->
            Modifier
                .height(IntrinsicSize.Min)
                .heightIn(min = row.height)
        }
        LowerTiles(glance, onOpen) { row ->
            Modifier
                .height(IntrinsicSize.Min)
                .heightIn(min = row.height)
        }
    }
}

/** Both halves of the tiles beside each other, so a tabletop shows them all without scrolling. */
@Composable
private fun WideTiles(glance: Glance, onOpen: (Destination) -> Unit, onPlay: (Boolean) -> Unit) {
    val height = WideTilesHeight * LocalDensity.current.fontScale
    Row(Modifier
        .fillMaxWidth()
        .height(height), Arrangement.spacedBy(Gap)) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(Gap)) {
            UpperTiles(glance, onOpen, onPlay) { row -> Modifier.weight(row.height.value) }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(Gap)) {
            LowerTiles(glance, onOpen) { row -> Modifier.weight(row.height.value) }
        }
    }
}

@Composable
private fun ColumnScope.UpperTiles(
    glance: Glance,
    onOpen: (Destination) -> Unit,
    onPlay: (Boolean) -> Unit,
    height: ColumnScope.(TileRow) -> Modifier,
) {
    TwoTiles(height(TileRow.Sky).unfoldIn(3)) {
        WeatherTile(glance, onOpen, Modifier.weight(1f))
        MusicTile(glance, onOpen, onPlay, Modifier.weight(1f))
    }
    LettersTile(glance, onOpen, height(TileRow.Letters).unfoldIn(5))
}

@Composable
private fun ColumnScope.LowerTiles(
    glance: Glance,
    onOpen: (Destination) -> Unit,
    height: ColumnScope.(TileRow) -> Modifier,
) {
    TwoTiles(height(TileRow.Numbers).unfoldIn(7)) {
        WhiteTile(
            Destination.Wallet,
            onOpen,
            Modifier.weight(1f),
            glance.leftToday.yen(),
            "left for today"
        ) {
            Meter(
                1f - glance.leftToday / glance.budget.toFloat(),
                "Budget used today",
                Modifier.padding(top = 8.dp)
            )
        }
        WhiteTile(
            Destination.Move,
            onOpen,
            Modifier.weight(1f),
            glance.steps.grouped(),
            glance.stepsNote
        )
    }
    TwoTiles(height(TileRow.Home).unfoldIn(9)) {
        WhiteTile(Destination.Rooms, onOpen, Modifier.weight(1f), glance.lamps, glance.warmth)
        WhiteTile(Destination.Kitchen, onOpen, Modifier.weight(1f), glance.dish, glance.dinner)
    }
}

@Composable
private fun TwoTiles(modifier: Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Gap), content = content)

@Composable
private fun WeatherTile(glance: Glance, onOpen: (Destination) -> Unit, modifier: Modifier) {
    ColouredTile(Destination.Weather, onOpen, modifier) {
        FittingText("${glance.temperature}°", Orime.type.hero)
        Text(glance.sky, style = Orime.type.label)
    }
}

@Composable
private fun MusicTile(
    glance: Glance,
    onOpen: (Destination) -> Unit,
    onPlay: (Boolean) -> Unit,
    modifier: Modifier
) {
    val colors = Destination.Music.sheet.colors(Orime.paper.isDark)
    val play = @Composable {
        PaperIconToggle(
            checked = glance.isPlaying,
            onCheckedChange = onPlay,
            icon = R.drawable.ic_play_arrow_fill,
            checkedIcon = R.drawable.ic_pause_fill,
            label = "Play",
            container = colors.back,
            tint = colors.onBack,
            checkedTint = colors.onBack,
        )
    }
    ColouredTile(
        Destination.Music,
        onOpen,
        modifier,
        turn = rememberTurning(glance.isPlaying),
        action = play
    ) {
        FittingText(glance.track, Orime.type.title, Modifier.padding(end = 20.dp))
        Text(glance.artist, style = Orime.type.small)
    }
}

@Composable
private fun LettersTile(glance: Glance, onOpen: (Destination) -> Unit, modifier: Modifier) {
    WhitePaper(Destination.Mail, onOpen, modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxHeight(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            FoldedPaper(Destination.Mail.figure, Modifier.size(56.dp))
            Column(Modifier
                .weight(1f)
                .padding(end = 16.dp)) {
                Text(newLetters(glance.unread), style = Orime.type.heading)
                Text(glance.newestLetter, color = Orime.sheet.onGroundSoft, style = Orime.type.body)
            }
        }
    }
}

private fun newLetters(count: Int) = when (count) {
    0 -> "No new letters"
    1 -> "1 new letter"
    else -> "$count new letters"
}

/** Paper with its coloured side up. Under the words, the figure sits in the corner opposite [action], turned by [turn] degrees. */
@Composable
private fun ColouredTile(
    destination: Destination,
    onOpen: (Destination) -> Unit,
    modifier: Modifier,
    turn: () -> Float = { 0f },
    action: @Composable () -> Unit = {},
    words: @Composable ColumnScope.() -> Unit,
) {
    val dark = Orime.paper.isDark
    val colors = remember(destination, dark) { destination.sheet.colors(dark) }
    OnSheet(colors) {
        OpenableCard(
            onClick = { onOpen(destination) },
            onClickLabel = "Open ${destination.title}",
            modifier = modifier.fillMaxHeight(),
            contentColor = colors.onFront,
            background = Modifier.creased(colors.front, Creases.Fan),
        ) {
            words()
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
                action()
                Box(Modifier.weight(1f), Alignment.BottomEnd) {
                    TurningFigure(
                        destination,
                        colors.turnedOver(),
                        turn
                    )
                }
            }
        }
    }
}

/** Paper with its white side up: the corner that is folded over shows the colour underneath. */
@Composable
private fun WhitePaper(
    destination: Destination,
    onOpen: (Destination) -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paper = Orime.paper
    val colors =
        remember(destination, paper) { destination.sheet.colors(paper.isDark).onDesk(paper) }
    OnSheet(colors) {
        OpenableCard(
            { onOpen(destination) },
            "Open ${destination.title}",
            modifier,
            earColor = colors.front,
            content = content
        )
    }
}

@Composable
private fun WhiteTile(
    destination: Destination,
    onOpen: (Destination) -> Unit,
    modifier: Modifier,
    value: String,
    detail: String,
    extra: @Composable () -> Unit = {},
) {
    val isLow = hasWidePages
    WhitePaper(destination, onOpen, modifier.fillMaxHeight()) {
        if (!isLow) FoldedPaper(destination.figure, Modifier.size(44.dp))
        Spacer(Modifier
            .weight(1f)
            .heightIn(min = 6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                FittingText(value, Orime.type.title)
                Text(detail, color = Orime.sheet.onGroundSoft, style = Orime.type.small)
            }
            if (isLow) FoldedPaper(destination.figure, Modifier.size(44.dp))
        }
        extra()
    }
}

@Composable
private fun TurningFigure(destination: Destination, colors: SheetColors, turn: () -> Float) =
    FoldedPaper(
        destination.figure,
        Modifier
            .sizeIn(maxWidth = 64.dp, maxHeight = 64.dp)
            .aspectRatio(1f)
            .graphicsLayer { rotationZ = turn() },
        colors
    )
