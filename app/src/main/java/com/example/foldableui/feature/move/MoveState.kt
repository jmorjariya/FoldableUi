package com.example.foldableui.feature.move

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.R
import com.example.foldableui.day.asClock
import com.example.foldableui.day.grouped
import java.util.Locale
import kotlin.math.ceil

/** What a day on foot is measured by. [thisMorning] is what the climb and the market came to. */
enum class Measure(
    val unit: String,
    val inWords: String,
    val goal: Int,
    val thisMorning: Int,
    @param:DrawableRes val icon: Int
) {
    Steps("steps", "steps", goal = 12_000, thisMorning = 14_208, R.drawable.ic_footprint),
    Floors("floors", "floors", goal = 80, thisMorning = 64, R.drawable.ic_stairs),
    Minutes("minutes", "minutes on your feet", goal = 150, thisMorning = 131, R.drawable.ic_timer),
}

enum class WalkStage { Resting, CountingDown, Walking, Paused }

private const val COUNTDOWN_SECONDS = 3f
private const val STEPS_PER_SECOND = 1.8f
private const val KILOMETRES_PER_STEP = 0.00072f
private const val SECONDS_IN_MINUTE = 60

/** The goals of the day, the walk that may be under way, and the place on this morning's climb being looked at. */
@Stable
class MoveState {

    var chosen by mutableStateOf(Measure.Steps)

    /** Where on the climb the fox stands, as a share of its length. */
    var share by mutableFloatStateOf(climb.summit.share)

    var stage by mutableStateOf(WalkStage.Resting)
        private set

    /** Seconds on the walk under way, and on those already finished. */
    var walked by mutableFloatStateOf(0f)
        private set
    private var walkedBefore by mutableFloatStateOf(0f)
    private var untilStart by mutableFloatStateOf(COUNTDOWN_SECONDS)
    private var lastWalk by mutableStateOf<String?>(null)

    val isRunning: Boolean get() = stage == WalkStage.CountingDown || stage == WalkStage.Walking
    val canFinish: Boolean get() = stage == WalkStage.Walking || stage == WalkStage.Paused
    val countdown: Int get() = ceil(untilStart).toInt()

    /** Kilometres on the walk under way. */
    val distance: Float get() = stepsIn(walked) * KILOMETRES_PER_STEP

    internal val stop: Stop get() = climb.stopAt(share)
    internal val nextStop: Stop? get() = climb.stops.firstOrNull { it.share > share }
    internal val previousStop: Stop? get() = climb.stops.lastOrNull { it.share < share }

    fun count(measure: Measure): Int = measure.thisMorning + when (measure) {
        Measure.Steps -> stepsIn(walkedBefore + walked)
        Measure.Floors -> 0
        Measure.Minutes -> (walkedBefore + walked).toInt() / SECONDS_IN_MINUTE
    }

    /** More than 1 once the goal has been passed. */
    fun progress(measure: Measure): Float = count(measure) / measure.goal.toFloat()

    fun remark(measure: Measure): String {
        val missing = measure.goal - count(measure)
        return "${measure.inWords}, " + when {
            missing > 0 -> "${missing.grouped()} to go"
            missing == 0 -> "goal reached"
            else -> "${(-missing).grouped()} past your goal"
        }
    }

    /** What there is to say about the walk at each [stage] of it. */
    fun noteOn(stage: WalkStage): String = when (stage) {
        WalkStage.Resting -> lastWalk ?: "It is 2.5 km to the paper workshop"
        WalkStage.CountingDown -> "Get ready"
        WalkStage.Walking -> "${distance.inKilometres()} so far"
        WalkStage.Paused -> "Paused after ${distance.inKilometres()}"
    }

    /** Starts a walk, calls it off while it is counting down, and afterwards pauses it and goes on. */
    fun startOrPause() {
        if (stage == WalkStage.Resting) untilStart = COUNTDOWN_SECONDS
        stage = when (stage) {
            WalkStage.Resting -> WalkStage.CountingDown
            WalkStage.CountingDown -> WalkStage.Resting
            WalkStage.Walking -> WalkStage.Paused
            WalkStage.Paused -> WalkStage.Walking
        }
    }

    /** Adds the walk to the day. */
    fun finish() {
        if (!canFinish) return
        lastWalk = "${distance.inKilometres()} in ${walked.toInt().asClock()} added to your day"
        walkedBefore += walked
        walked = 0f
        stage = WalkStage.Resting
    }

    fun advance(seconds: Float) {
        when (stage) {
            WalkStage.CountingDown -> countDown(seconds)
            WalkStage.Walking -> walked += seconds
            else -> Unit
        }
    }

    /** Whatever is left of [seconds] once the countdown is over has already been walked. */
    private fun countDown(seconds: Float) {
        untilStart -= seconds
        if (untilStart > 0f) return
        walked = -untilStart
        stage = WalkStage.Walking
    }

    private fun stepsIn(seconds: Float): Int = (seconds * STEPS_PER_SECOND).toInt()
}

private fun Float.inKilometres(): String = "%.2f km".format(Locale.UK, this)
