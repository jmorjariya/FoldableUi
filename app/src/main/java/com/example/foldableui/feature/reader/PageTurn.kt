package com.example.foldableui.feature.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import com.example.foldableui.ui.motion.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private const val TURN_MILLIS = 620

/** How far a page can be lifted when there is nothing behind it. */
private const val STUCK = 0.07f

/** Turning a leaf: from -1, lying on the side before this opening, through 0, to 1, lying on the side after it. */
@Stable
internal class PageTurn(
    private val scope: CoroutineScope,
    private val canTurn: (direction: Int) -> Boolean,
    private val onTurned: (direction: Int) -> Unit,
) {
    private val leaf = Animatable(0f)

    /** The side on which a leaf in the air is going to land. */
    private var landing = 0

    val turned: Float get() = leaf.value

    fun drag(by: Float) {
        val least = if (canTurn(-1)) -1f else -STUCK
        val most = if (canTurn(1)) 1f else STUCK
        scope.launch { leaf.snapTo((leaf.value + by).coerceIn(least, most)) }
    }

    /** Lets go: a flick carries the leaf over, otherwise it falls to the nearer side. */
    fun letGo(flick: Int) {
        landing = when {
            abs(leaf.value) <= STUCK && !canTurn(leaf.value.sign.toInt()) -> 0
            flick != 0 && flick == leaf.value.sign.toInt() -> flick
            else -> leaf.value.roundToInt()
        }
        scope.launch {
            leaf.animateTo(landing.toFloat(), Motion.settle())
            finish()
        }
    }

    fun turn(direction: Int) {
        scope.launch {
            // A second tap while a leaf is still in the air puts that one down first.
            if (leaf.value != 0f) finish()
            if (canTurn(direction)) {
                landing = direction
                leaf.animateTo(
                    direction.toFloat(),
                    tween(TURN_MILLIS, easing = FastOutSlowInEasing)
                )
                finish()
            } else {
                leaf.animateTo(STUCK * direction, Motion.crisp())
                leaf.animateTo(0f, Motion.settle())
            }
        }
    }

    private suspend fun finish() {
        val direction = landing
        landing = 0
        if (direction != 0 && canTurn(direction)) onTurned(direction)
        leaf.snapTo(0f)
    }
}
