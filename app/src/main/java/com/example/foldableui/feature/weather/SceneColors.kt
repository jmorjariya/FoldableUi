package com.example.foldableui.feature.weather

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.example.foldableui.ui.theme.Sheet

private val slate = Color(0xFF3F6472)
private val haze = Color(0xFFC3D2D7)
private val peach = Color(0xFFFFB98A)
private val maple = Color(0xFFE8552B)
private val bark = Color(0xFF8C2F1B)

/** Sheets of sky at sunset from the top down. Blue mixed straight into peach would turn grey, so it goes by way of violet. */
private val sunsetSky = listOf(
    Sheet.Cerulean.front,
    Color(0xFF4B7DB4),
    Color(0xFF9D8CC4),
    Color(0xFFF0A3A0),
    Color(0xFFFFC493)
)
internal val SKY_SHEETS = sunsetSky.size

/** What everything in the picture is mixed from at one moment. */
internal class SceneColors(val light: SkyLight, val cloud: Float) {
    private val sheet = Sheet.Cerulean
    private val glow = light.glow * (1f - cloud * 0.6f)
    private val pale = lerp(lerp(sheet.front, sheet.wash, 0.8f), haze, cloud * 0.7f)
    private val sunlight = lerp(sheet.wash, peach, glow)

    val dark: Color = sheet.deep
    val lamp: Color = sheet.back
    val moon: Color = sheet.wash

    /** The sheets of sky from the highest (0) to the one at the horizon. The highest is always dark enough to write on. */
    fun sky(index: Int): Color {
        val depth = index / (SKY_SHEETS - 1f)
        val day = lerp(lerp(sheet.front, slate, cloud * 0.55f), pale, depth)
        val night = lerp(sheet.front, sheet.deep, 0.86f - depth * 0.4f)
        return lerp(lerp(day, sunsetSky[index], glow), night, light.night)
    }

    /** The nearest land is dark, then comes the full colour of the paper, and the furthest is pale. */
    fun land(distance: Float): Color {
        val byDay = if (distance < 0.5f) {
            lerp(lerp(sheet.front, sheet.deep, 0.62f), sheet.front, distance * 2f)
        } else {
            lerp(sheet.front, pale, (distance - 0.5f) * 1.1f)
        }
        return lerp(
            lerp(byDay, slate, cloud * 0.4f),
            sheet.deep,
            light.night * (0.74f - distance * 0.3f)
        )
    }

    /** A slope at [distance] that faces the sun by [facing], from 1 to -1 for one that is turned away from it. */
    fun slope(distance: Float, facing: Float): Color {
        val day = 0.3f + 0.7f * (1f - light.night)
        // The last light only reaches the far hills; the near ones are already in the shade.
        val reach = lerp(0.15f + 0.15f * distance, 0.7f * distance * distance * distance, glow)
        return if (facing > 0f) lerp(land(distance), sunlight, facing * reach * day) else lerp(
            land(
                distance
            ), dark, -facing * 0.26f * day
        )
    }

    /** The two halves of a tree that has turned from gold to [red]. */
    fun leaves(red: Float): Pair<Color, Color> {
        val lit = lerp(lamp, maple, red)
        val gloom = light.night * 0.72f + (1f - light.night) * cloud * 0.18f
        return lerp(lit, dark, gloom) to lerp(lerp(lit, bark, 0.34f), dark, gloom)
    }

    fun clouds(): Color = lerp(lerp(pale, Color.White, 0.62f), dark, light.night * 0.62f)
}
