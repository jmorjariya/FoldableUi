package com.example.foldableui.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/** The app moves in three ways, and every animation picks one of them. */
object Motion {

    /** Anything under a finger: presses, switches, digits. */
    fun <T> crisp(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.7f, stiffness = 900f)

    /** Anything that travels: selections, panes, sheets of paper sliding over the desk. */
    fun <T> settle(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 300f)

    /** Paper opening: quick to lift, slow to lie flat. */
    val Unfold: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    const val UNFOLD_MILLIS = 640
}
