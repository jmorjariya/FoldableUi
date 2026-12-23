package com.example.foldableui.testing

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.foldableui.ui.fold.Hinge

/** Every window a screen has to look right in, with the hinge as the app would see it. */
enum class TestWindow(val size: DpSize, val hinge: Hinge? = null) {
    NarrowCover(DpSize(360.dp, 800.dp)),
    GalaxyS26Ultra(DpSize(412.dp, 891.dp)),
    Pixel10Pro(DpSize(427.dp, 952.dp)),
    PhoneLandscape(DpSize(891.dp, 412.dp)),
    SmallPhoneLandscape(DpSize(800.dp, 360.dp)),
    NarrowUnfolded(DpSize(673.dp, 841.dp), verticalHinge(336.5.dp, 841.dp, isHalfOpen = false)),
    SmallUnfolded(DpSize(750.dp, 832.dp), verticalHinge(375.dp, 832.dp, isHalfOpen = false)),
    Unfolded(DpSize(852.dp, 883.dp), verticalHinge(426.dp, 883.dp, isHalfOpen = false)),
    Book(DpSize(852.dp, 883.dp), verticalHinge(426.dp, 883.dp, isHalfOpen = true)),
    Tabletop(DpSize(883.dp, 851.dp), horizontalHinge(425.dp, 883.dp, isHalfOpen = true)),
    FlipTabletop(DpSize(412.dp, 960.dp), horizontalHinge(480.dp, 412.dp, isHalfOpen = true)),
}

fun verticalHinge(x: Dp, height: Dp, isHalfOpen: Boolean, gap: Dp = 0.dp) =
    Hinge(DpRect(x, 0.dp, x + gap, height), isVertical = true, isHalfOpen = isHalfOpen)

fun horizontalHinge(y: Dp, width: Dp, isHalfOpen: Boolean, gap: Dp = 0.dp) =
    Hinge(DpRect(0.dp, y, width, y + gap), isVertical = false, isHalfOpen = isHalfOpen)
