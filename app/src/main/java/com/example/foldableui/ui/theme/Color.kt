package com.example.foldableui.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.util.lerp

/** The desk everything lies on: cool white paper with blue shadows, or the same desk at night. */
@Immutable
data class PaperColors(
    val desk: Color,
    val paper: Color,
    val shade: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val isDark: Boolean,
)

val LightPaper = PaperColors(
    desk = Color(0xFFEDF0F6),
    paper = Color(0xFFFFFFFF),
    shade = Color(0xFFDCE2EE),
    ink = Color(0xFF141A2A),
    inkSoft = Color(0xFF525D78),
    inkFaint = Color(0xFF737E99),
    isDark = false,
)

val DarkPaper = PaperColors(
    desk = Color(0xFF0C101A),
    paper = Color(0xFF171D2C),
    shade = Color(0xFF252E42),
    ink = Color(0xFFEEF2FA),
    inkSoft = Color(0xFFA3AEC7),
    inkFaint = Color(0xFF76829E),
    isDark = true,
)

/**
 * A sheet of two-sided origami paper. [front] fills large shapes, [back] answers it wherever the
 * paper folds over, [deep] is its ink and [wash] its palest tint. Never set small text in [front].
 */
enum class Sheet(val front: Color, val back: Color, val deep: Color, val wash: Color) {
    Vermilion(Color(0xFFD93A24), Color(0xFFFFD9CC), Color(0xFF3D0E08), Color(0xFFFFF3EF)),
    Indigo(Color(0xFF3243B8), Color(0xFFF8DB8C), Color(0xFF111640), Color(0xFFF0F1FC)),
    Plum(Color(0xFF8A2167), Color(0xFFFFA183), Color(0xFF2E0A22), Color(0xFFFCEFF6)),
    Cobalt(Color(0xFF1767D2), Color(0xFFBFE1FF), Color(0xFF06244C), Color(0xFFEDF5FF)),
    Persimmon(Color(0xFFF2721D), Color(0xFFFFE0B8), Color(0xFF3E1802), Color(0xFFFFF4E9)),
    Pine(Color(0xFF0D6B53), Color(0xFFCBEF8C), Color(0xFF05281F), Color(0xFFEBF7F1)),
    Cerulean(Color(0xFF0A7A9B), Color(0xFFFFD257), Color(0xFF042C39), Color(0xFFE9F6FA)),
    Matcha(Color(0xFF587416), Color(0xFFFBD5E1), Color(0xFF212D05), Color(0xFFF4F8E8)),
    Marigold(Color(0xFFF4A409), Color(0xFF343A73), Color(0xFF1A1D40), Color(0xFFFFF6E3)),
    Teal(Color(0xFF177466), Color(0xFFFF8264), Color(0xFF072E28), Color(0xFFE8F6F3)),
    Violet(Color(0xFF6A4CE0), Color(0xFFEAF07A), Color(0xFF1D1250), Color(0xFFF2EFFE)),
    Azalea(Color(0xFFD0246A), Color(0xFFFFD0DE), Color(0xFF450A22), Color(0xFFFFF0F5)),
}

/** A [Sheet] resolved for the current theme, with a readable ink for every surface. */
@Immutable
data class SheetColors(
    val front: Color,
    val onFront: Color,
    val back: Color,
    val onBack: Color,
    val deep: Color,
    val ground: Color,
    val raised: Color,
    val line: Color,
    val onGround: Color,
    val onGroundSoft: Color,
    val isDark: Boolean,
    /** Folded with its back outside, for figures that lie on the front of their own sheet. */
    val isTurnedOver: Boolean = false,
) {
    /** The front, darkened or lightened just enough for icons, thin lines and bars to stand out from the paper. */
    val mark: Color = markOn(front, onGround, listOf(ground, raised))

    /** For what can be pressed on a notice, which is a slip of [onGround]: light on a dark one, coloured on a light one. */
    val onNotice: Color =
        markOn(if (isDark) front else back, ground, listOf(onGround), LEAST_TEXT_CONTRAST)

    /** The colour of the shade inside a fold. */
    val shadow: Color get() = if (isDark) Color.Black else deep

    fun turnedOver(): SheetColors = copy(isTurnedOver = !isTurnedOver)

    /** Paper at [tone] (-1 in full shade, 1 in full light); [backness] 0 shows the front, 1 the back. */
    fun facet(tone: Float, backness: Float): Color {
        val base = if (isTurnedOver) lerp(back, lining, backness) else lerp(front, back, backness)
        val paleness = if (isTurnedOver) 1f else backness
        return if (tone >= 0f) {
            lerp(base, Color.White, tone * lerpAmount(FRONT_LIGHT, BACK_LIGHT, paleness))
        } else {
            lerp(base, deep, -tone * lerpAmount(FRONT_SHADE, BACK_SHADE, paleness))
        }
    }

    /** What shows inside the folds of turned-over paper. Never the front, which it would vanish into. */
    private val lining: Color get() = lerp(back, Color.White, LINING_WHITENESS)

    /** The same sheet lying on the neutral desk instead of its own tinted ground. */
    fun onDesk(paper: PaperColors): SheetColors = copy(
        ground = paper.desk,
        raised = paper.paper,
        line = paper.shade,
        onGround = paper.ink,
        onGroundSoft = paper.inkSoft,
    )

    /** The same sheet lying with its coloured side up. The back of the paper is now what stands out. */
    fun colourSideUp(): SheetColors {
        val pale = if (isDark) onGround else ground
        val coloured = if (isDark) lerp(front, deep, DIMMED) else front
        return copy(
            front = back,
            onFront = onBack,
            back = pale,
            onBack = deep,
            ground = coloured,
            raised = lerp(coloured, deep, 0.2f),
            line = lerp(coloured, pale, 0.24f),
            onGround = pale,
            onGroundSoft = lerp(pale, coloured, 0.14f),
        )
    }

    private fun lerpAmount(front: Float, back: Float, t: Float) = front + (back - front) * t

    private companion object {
        const val FRONT_LIGHT = 0.42f
        const val BACK_LIGHT = 0.7f
        const val FRONT_SHADE = 0.55f
        const val BACK_SHADE = 0.34f
        const val LINING_WHITENESS = 0.66f
        const val DIMMED = 0.5f
    }
}

fun Sheet.colors(dark: Boolean): SheetColors = SheetColors(
    front = front,
    onFront = inkOn(front),
    back = back,
    onBack = inkOn(back),
    deep = deep,
    ground = if (dark) lerp(deep, Color.Black, 0.25f) else wash,
    raised = if (dark) lerp(deep, Color.White, 0.07f) else Color.White,
    line = if (dark) lerp(deep, Color.White, 0.18f) else lerp(wash, deep, 0.13f),
    onGround = if (dark) wash else deep,
    onGroundSoft = if (dark) lerp(wash, deep, 0.28f) else lerp(wash, deep, 0.7f),
    isDark = dark,
)

/** The same sheet before it was dyed: plain grey paper. */
fun SheetColors.undyed(paper: PaperColors): SheetColors = copy(
    front = lerp(paper.shade, paper.inkFaint, 0.42f),
    back = lerp(paper.shade, paper.paper, 0.35f),
    deep = lerp(paper.inkFaint, paper.ink, if (isDark) 0f else 0.35f),
)

/** Blends every colour of two sheets, for paper that changes from one to the other. */
fun lerp(start: SheetColors, stop: SheetColors, fraction: Float): SheetColors = SheetColors(
    front = lerp(start.front, stop.front, fraction),
    onFront = lerp(start.onFront, stop.onFront, fraction),
    back = lerp(start.back, stop.back, fraction),
    onBack = lerp(start.onBack, stop.onBack, fraction),
    deep = lerp(start.deep, stop.deep, fraction),
    ground = lerp(start.ground, stop.ground, fraction),
    raised = lerp(start.raised, stop.raised, fraction),
    line = lerp(start.line, stop.line, fraction),
    onGround = lerp(start.onGround, stop.onGround, fraction),
    onGroundSoft = lerp(start.onGroundSoft, stop.onGroundSoft, fraction),
    isDark = stop.isDark,
    isTurnedOver = stop.isTurnedOver,
)

private const val LUMINANCE_OFFSET = 0.05f
private const val LEAST_MARK_CONTRAST = 3f
private const val LEAST_TEXT_CONTRAST = 4.5f
private const val MARK_STEPS = 20

/** White or the sheet's own deep ink, whichever stands out more on [surface]. */
private fun Sheet.inkOn(surface: Color): Color =
    if (contrast(Color.White, surface) >= contrast(deep, surface)) Color.White else deep

/** [front] in its own hue, only as much darker or lighter as it takes to show on every one of [papers]. */
private fun markOn(
    front: Color,
    ink: Color,
    papers: List<Color>,
    least: Float = LEAST_MARK_CONTRAST
): Color {
    val (lightness, a, b) = front.convert(ColorSpaces.Oklab)
    val end = if (ink.luminance() < papers.first().luminance()) 0f else 1f
    return (0 until MARK_STEPS).asSequence()
        .map { step ->
            Color(
                lerp(lightness, end, step / MARK_STEPS.toFloat()),
                a,
                b,
                colorSpace = ColorSpaces.Oklab
            ).convert(ColorSpaces.Srgb)
        }
        .firstOrNull { mark -> papers.all { contrast(mark, it) >= least } }
        ?: ink
}

private fun contrast(a: Color, b: Color): Float {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
}
