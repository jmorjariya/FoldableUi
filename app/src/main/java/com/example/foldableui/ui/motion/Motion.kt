package com.example.foldableui.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** The app moves in a few ways, and every animation picks one of them. */
object Motion {

    /** Anything under a finger: presses, switches, digits. */
    fun <T> crisp(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.7f, stiffness = 900f)

    /** Anything that travels: selections, panes, sheets of paper sliding over the desk. */
    fun <T> settle(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 300f)

    /**
     * Boxes that change size or place on the page. Unlike the springs this never overshoots, because
     * a box that is asked to be smaller than nothing crashes the layout.
     */
    fun <T> glide(): FiniteAnimationSpec<T> = tween(GLIDE_MILLIS, easing = Unfold)

    /** Paper opening: quick to lift, slow to lie flat. */
    val Unfold: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /**
     * Gathers speed until the very end, for what leaves the screen. A curve of one's own can lack a
     * value just before its end, and then crash there, so MotionTest looks at every one in here.
     */
    val TakeOff: Easing = EaseInCubic

    const val UNFOLD_MILLIS = 640
    private const val GLIDE_MILLIS = 520
}
