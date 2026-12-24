package com.example.foldableui.ui.paper

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp

/** One flat area of a creased surface, in hundredths of its width and height. */
class Panel(val tone: Float, vararg val xy: Int)

/** Fold lines left in a large surface that has been folded and opened again. */
enum class Creases(val panels: List<Panel>) {

    /** One slanted fold, for buttons and other small pieces. */
    Slant(
        listOf(
            Panel(0.5f, 0, 0, 58, 0, 44, 100, 0, 100),
            Panel(-0.35f, 58, 0, 100, 0, 100, 100, 44, 100),
        ),
    ),

    /** Folds meeting low on the left, for hero panels. */
    Fan(
        listOf(
            Panel(0.55f, 0, 0, 38, 0, 22, 100, 0, 100),
            Panel(-0.15f, 38, 0, 78, 0, 22, 100),
            Panel(-0.6f, 78, 0, 100, 0, 100, 34, 22, 100),
            Panel(0.2f, 100, 34, 100, 100, 22, 100),
        ),
    ),

    /** Quartered like a map or a letter. */
    Quarters(
        listOf(
            Panel(0.4f, 0, 0, 50, 0, 50, 50, 0, 50),
            Panel(-0.25f, 50, 0, 100, 0, 100, 50, 50, 50),
            Panel(-0.1f, 0, 50, 50, 50, 50, 100, 0, 100),
            Panel(-0.5f, 50, 50, 100, 50, 100, 100, 50, 100),
        ),
    ),
}

private const val LIGHTEN = 0.16f
private const val DARKEN = 0.2f

/** Fills the surface with [color], lit differently on each side of every fold. */
fun Modifier.creased(
    color: Color,
    creases: Creases = Creases.Slant,
    strength: Float = 1f
): Modifier =
    creased(creases, strength) { color }

/** As above, for a [color] that animates: it is only read while drawing. */
fun Modifier.creased(creases: Creases, strength: Float = 1f, color: () -> Color): Modifier =
    drawWithCache {
        val panels = creases.panels.map { panel ->
            val points = panel.xy.toList()
                .chunked(2) { (x, y) -> Offset(x / 100f * size.width, y / 100f * size.height) }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            path to panel.tone * strength
        }
        onDrawBehind {
            val paper = color()
            drawRect(paper)
            panels.forEach { (path, tone) -> drawPath(path, paper.litBy(tone)) }
        }
    }

private fun Color.litBy(tone: Float) =
    if (tone >= 0f) lerp(this, Color.White, tone * LIGHTEN) else lerp(
        this,
        Color.Black,
        -tone * DARKEN
    )
