package com.example.foldableui.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.foldableui.R
import java.util.concurrent.ConcurrentHashMap

/** Width of display type when the device is closed, and when it is open. Mona Sans spans 75–125. */
const val CLOSED_WIDTH = 92
const val OPEN_WIDTH = 118
private const val TEXT_WIDTH = 100
private const val WIDTH_STEP = 2

private val families = ConcurrentHashMap<Pair<Int, Int>, FontFamily>()

/** Mona Sans at an exact weight and width. Instances are shared because each one costs a typeface. */
fun mona(weight: Int, width: Int = TEXT_WIDTH): FontFamily {
    val stepped = width - width % WIDTH_STEP
    return families.getOrPut(weight to stepped) {
        FontFamily(
            Font(
                resId = R.font.mona_sans,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.width(stepped.toFloat()),
                ),
            ),
        )
    }
}

/** Literata was drawn for reading books on screens, so it only appears where there is a book. */
val BookFamily = FontFamily(
    Font(
        R.font.literata,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        R.font.literata,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(560))
    ),
)

@Immutable
data class OrimeType(
    val hero: TextStyle,
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val small: TextStyle,
)

fun orimeType(displayWidth: Int = CLOSED_WIDTH) = OrimeType(
    hero = monaStyle(56.sp, 56.sp, 820, displayWidth, (-0.02).em),
    display = monaStyle(38.sp, 42.sp, 800, displayWidth, (-0.015).em),
    title = monaStyle(24.sp, 29.sp, 720, TEXT_WIDTH, (-0.01).em),
    heading = monaStyle(18.sp, 24.sp, 680),
    body = monaStyle(16.sp, 24.sp, 440),
    label = monaStyle(14.sp, 19.sp, 600),
    small = monaStyle(12.5.sp, 17.sp, 540),
)

private fun monaStyle(
    size: TextUnit,
    line: TextUnit,
    weight: Int,
    width: Int = TEXT_WIDTH,
    spacing: TextUnit = 0.em,
) = TextStyle(
    fontFamily = mona(weight, width),
    fontWeight = FontWeight(weight),
    fontSize = size,
    lineHeight = (line.value / size.value).em,
    letterSpacing = spacing,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)
