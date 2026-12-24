package com.example.foldableui.feature.music

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.components.PageTitle
import com.example.foldableui.ui.fold.FoldPages
import com.example.foldableui.ui.fold.LocalFold
import com.example.foldableui.ui.fold.Page
import com.example.foldableui.ui.fold.Spread
import com.example.foldableui.ui.fold.WideColumns
import com.example.foldableui.ui.fold.hasWidePages
import com.example.foldableui.ui.fold.pagePadding
import com.example.foldableui.ui.motion.unfoldIn

private val LargestWheel = 380.dp
private val WheelOnPhone = 316.dp

/** The pointer reaches out over the edge of the wheel by a little less than this. */
private val PointerRoom = 14.dp

/** The album as a wheel to turn and a list to pick from. On a tabletop the wheel stands up like a record on show. */
@Composable
fun MusicScreen(music: MusicState) {
    when (LocalFold.current.spread) {
        Spread.Single -> Page {
            AlbumWheel(
                music,
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp)
                    .widthIn(max = WheelOnPhone)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .unfoldIn(0),
            )
            Player(music, Modifier.unfoldIn(2))
            TrackList(music, Modifier.unfoldIn(4))
        }

        is Spread.Facing -> FoldPages(
            first = { AlbumPage(music, hasTitle = true) },
            second = { PlayerPage(music) },
        )

        is Spread.Stacked -> FoldPages(
            first = {
                if (hasWidePages) WideAlbumPage(music) else AlbumPage(
                    music,
                    hasTitle = false
                )
            },
            second = { if (hasWidePages) WidePlayerPage(music) else PlayerPage(music) },
        )
    }
}

@Composable
private fun WideAlbumPage(music: MusicState) =
    WideColumns(first = { AlbumPage(music, hasTitle = false) }, second = { TitlePage() })

@Composable
private fun WidePlayerPage(music: MusicState) =
    WideColumns(first = { Page { Player(music) } }, second = { Page { TrackList(music) } })

@Composable
private fun AlbumPage(music: MusicState, hasTitle: Boolean) {
    Column(Modifier
        .fillMaxSize()
        .pagePadding()) {
        if (hasTitle) AlbumTitle()
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = if (hasTitle) PointerRoom else 0.dp),
            contentAlignment = Alignment.Center
        ) {
            AlbumWheel(
                music,
                Modifier
                    .sizeIn(maxWidth = LargestWheel, maxHeight = LargestWheel)
                    .aspectRatio(1f)
                    .unfoldIn(1),
            )
        }
    }
}

@Composable
private fun TitlePage() =
    Box(
        Modifier
            .fillMaxSize()
            .pagePadding(),
        contentAlignment = Alignment.CenterStart
    ) { AlbumTitle() }

@Composable
private fun AlbumTitle() = PageTitle(ALBUM, "$BAND, 30 minutes", Modifier.unfoldIn(0))

@Composable
private fun PlayerPage(music: MusicState) {
    Page {
        Player(music, Modifier.unfoldIn(2))
        TrackList(music, Modifier.unfoldIn(4))
    }
}
