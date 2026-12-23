package com.example.foldableui.feature.music

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldableui.R
import com.example.foldableui.day.asClock
import com.example.foldableui.ui.components.PaperIconButton
import com.example.foldableui.ui.components.PaperIconToggle
import com.example.foldableui.ui.components.PleatSlider
import com.example.foldableui.ui.components.RollingText
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.theme.Orime
import kotlin.math.abs
import kotlin.math.sin

private const val PLEATS = 44

/** What is playing and everything that can be done about it. The same height for every track. */
@Composable
internal fun Player(music: MusicState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TrackTitle(music.track.title)
                Text("$BAND, $ALBUM", color = Orime.sheet.onGroundSoft, style = Orime.type.body)
            }
            PaperIconToggle(
                checked = music.index in music.favourites,
                onCheckedChange = { music.toggleFavourite() },
                icon = R.drawable.ic_favorite,
                checkedIcon = R.drawable.ic_favorite_fill,
                label = "Favourite",
            )
        }
        Column {
            val seconds = music.position.toInt()
            PleatSlider(
                value = music.position / music.track.seconds,
                onValueChange = music::seek,
                label = "Position in the track",
                valueText = "${seconds.asClock()} of ${music.track.seconds.asClock()}",
                pleats = PLEATS,
                pleatHeight = { loudness(music.index, it) },
            )
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, Arrangement.SpaceBetween) {
                RollingText(seconds.asClock(), Orime.type.small, color = Orime.sheet.onGroundSoft)
                RollingText(music.track.seconds.asClock(), Orime.type.small, color = Orime.sheet.onGroundSoft)
            }
        }
        Transport(music)
    }
}

/** One line whatever the title, set smaller if it has to be, so what lies below never moves. */
@Composable
private fun TrackTitle(title: String) {
    AnimatedContent(
        targetState = title,
        transitionSpec = {
            slideInVertically(Motion.glide()) { it / 2 } + fadeIn(Motion.settle()) togetherWith
                slideOutVertically(Motion.glide()) { -it / 2 } + fadeOut(Motion.crisp())
        },
        label = "title",
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            // An empty line at full size, which holds the height for titles that are set smaller.
            Text("", Modifier.clearAndSetSemantics {}, style = Orime.type.display)
            Text(it, maxLines = 1, autoSize = TextAutoSize.StepBased(18.sp, 38.sp, 1.sp), style = Orime.type.display)
        }
    }
}

/** The shape of the track on paper. There is no recording to measure, so it only has to look like one. */
private fun loudness(track: Int, pleat: Int): Float {
    val swell = sin((pleat + track * 7) * 0.21f)
    val beat = sin((pleat + track) * 1.7f + track)
    return 0.42f + 0.38f * abs(swell) + 0.2f * abs(beat)
}

@Composable
private fun Transport(music: MusicState) {
    val sheet = Orime.sheet
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        PaperIconToggle(music.isShuffled, { music.isShuffled = it }, R.drawable.ic_shuffle, R.drawable.ic_shuffle, "Shuffle")
        PaperIconButton(R.drawable.ic_skip_previous_fill, "Previous track", music::previous, size = 60.dp)
        PaperIconToggle(
            checked = music.isPlaying,
            onCheckedChange = { music.isPlaying = it },
            icon = R.drawable.ic_play_arrow_fill,
            checkedIcon = R.drawable.ic_pause_fill,
            label = "Play",
            size = 76.dp,
            container = sheet.front,
            tint = sheet.onFront,
            checkedTint = sheet.onFront,
        )
        PaperIconButton(R.drawable.ic_skip_next_fill, "Next track", music::next, size = 60.dp)
        PaperIconButton(
            icon = if (music.repeat == Repeat.Track) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
            label = "Repeat",
            onClick = { music.repeat = Repeat.entries[(music.repeat.ordinal + 1) % Repeat.entries.size] },
            modifier = Modifier.semantics { stateDescription = music.repeat.label },
            tint = if (music.repeat == Repeat.Off) sheet.onGround else sheet.front,
        )
    }
}
