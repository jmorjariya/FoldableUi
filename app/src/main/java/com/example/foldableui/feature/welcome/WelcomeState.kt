package com.example.foldableui.feature.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.motion.Motion

private const val FLAT_ANGLE = 170f
private const val FOLDED_ANGLE = 95f
private const val LET_GO = 0.42f
private const val FOLD_MILLIS = 1500

/** How much of the crane a device open to [degrees] has folded: none when flat, all near a right angle. */
fun foldForHinge(degrees: Float): Float = ((FLAT_ANGLE - degrees) / (FLAT_ANGLE - FOLDED_ANGLE)).coerceIn(0f, 1f)

/** The sheet on the welcome screen. A finger, the button and the hinge all fold the same paper. */
@Stable
class WelcomeState(isFolded: Boolean = false) {

    private val fold = Animatable(if (isFolded) 1f else 0f)
    private var foldBeforeDrag = fold.value

    /** From a flat sheet (0) to a crane (1). */
    val progress: Float get() = fold.value

    /** Set as soon as the fold can no longer be undone, so the words can change along with the paper. */
    var isFolded by mutableStateOf(isFolded)
        private set

    fun grab() {
        foldBeforeDrag = fold.value
    }

    /** [distance] is how far the finger is from where it went down, as a share of a full fold. */
    suspend fun drag(distance: Float) {
        if (!isFolded) fold.snapTo((foldBeforeDrag + distance).coerceIn(0f, 1f))
    }

    suspend fun letGo() = if (fold.value >= LET_GO) finish() else fallOpen()

    suspend fun bend(degrees: Float) {
        val bent = foldForHinge(degrees)
        if (isFolded || bent <= fold.value) return
        fold.snapTo(bent)
        if (bent >= 1f) isFolded = true
    }

    suspend fun finish() {
        isFolded = true
        fold.animateTo(1f, tween(FOLD_MILLIS, easing = FastOutSlowInEasing))
    }

    private suspend fun fallOpen() {
        if (!isFolded) fold.animateTo(0f, Motion.settle())
    }

    companion object {
        val Saver = Saver<WelcomeState, Boolean>(save = { it.isFolded }, restore = { WelcomeState(it) })
    }
}

@Composable
fun rememberWelcomeState(): WelcomeState = rememberSaveable(saver = WelcomeState.Saver) { WelcomeState() }
