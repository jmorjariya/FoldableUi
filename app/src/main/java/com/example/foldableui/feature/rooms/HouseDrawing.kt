package com.example.foldableui.feature.rooms

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.example.foldableui.ui.paper.drawPaperTree
import com.example.foldableui.ui.theme.SheetColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FENCE = 0.5f
private const val THRESHOLD = 0.2f
private const val LANTERN_HEIGHT = 0.6f
private val lanternFoot = Offset(0.17f, 0.17f)

/** How many steps the light of a lamp reaches when it is dimmed right down, and at its brightest. */
private const val DIM_REACH = 1.7f
private const val FULL_REACH = 4.2f

/** Light mixed straight into the dark paper would turn grey. Instead it fades through its own colours. */
private val ember = Color(0xFFB5552B)
private val dusk = Color(0xFF6A3B52)

/** How much light each side of a block or a wall gets, depending on which way it faces. */
private const val TOP = 0.16f
private const val LEFT = 0.05f
private const val RIGHT = -0.14f

/** The inside of the sheet at night, and the colour of its outside for the lamps. */
internal class HouseColors(sheet: SheetColors) {
    val night: Color = lerp(sheet.back, sheet.deep, if (sheet.isDark) 0.5f else 0.12f)
    val paper: Color = lerp(sheet.back, Color.White, if (sheet.isDark) 0.14f else 0.22f)
    val flame: Color = lerp(sheet.front, Color.White, 0.78f)
    val glow: Color = sheet.front
    val ink: Color = sheet.deep

    /** From right beside a lamp to as far as its light reaches. */
    val lamplight: List<Color> =
        listOf(lerp(sheet.front, Color.White, 0.5f), sheet.front, ember, dusk)
}

/** Draws the rooms from the furthest to the nearest. [rise] folds the walls up, from flat on the table (0) to upright (1). */
internal class HouseDrawing(
    private val scope: DrawScope,
    private val path: Path,
    private val view: PlanView,
    private val colors: HouseColors,
    rise: Float,
) {
    private val leaning = cos(rise * PI.toFloat() / 2)
    private val standing = sin(rise * PI.toFloat() / 2)

    /** The room being drawn: how brightly it is lit and how far it is lifted. */
    private inner class Interior(val room: Room, val light: Float, val lift: Float) {
        val lamp = view.project(room.lamp, lift + LANTERN_HEIGHT / 2)
    }

    fun draw(light: (Room) -> Float, lift: (Room) -> Float) {
        Room.entries.sortedBy { view.nearness(it.floor.center) }.forEach { room ->
            Interior(room, light(room), lift(room) * LIFT).draw()
        }
    }

    private fun Interior.draw() {
        val (seenFromOutside, seenFromInside) = room.floor.sides()
            .partition { view.isTowardsViewer(it.outwards) }
        face(room.floor.corners().map { view.project(it, lift) }, tone = 0f)
        flooring()
        if (lift > 0f) outline()
        seenFromOutside.forEach { side ->
            val edge = listOf(
                view.project(side.from, lift),
                view.project(side.to, lift),
                view.project(side.to, -TRAY),
                view.project(side.from, -TRAY)
            )
            scope.drawPath(
                outlineOf(edge),
                lerp(colors.paper, colors.ink, if (side.isOnTheLeft()) 0.42f else 0.6f)
            )
        }
        seenFromInside.forEach { wall(it) }
        if (room == Room.Garden) garden()
        val lantern = Block(Rect(room.lamp - lanternFoot, room.lamp + lanternFoot), LANTERN_HEIGHT)
        listOfNotNull(room.furniture, lantern).sortedBy { view.nearness(it.foot.center) }
            .forEach { block(it, isLantern = it === lantern) }
        halo()
    }

    /** Sides that run down to the left of the picture get more light than those that run down to the right. */
    private fun Side.isOnTheLeft(): Boolean = view.project(from + outwards).x < view.project(from).x

    /** A part of the room, lit most where the lamp is near. */
    private fun Interior.face(corners: List<Offset>, tone: Float) {
        val outline = outlineOf(corners)
        if (light < 1f) scope.drawPath(outline, colors.paper.toned(tone))
        if (light <= 0f) return
        // A lamp comes on quickly, and from then on being brighter means reaching further.
        val shown = (light * 4f).coerceAtMost(1f)
        val reach = lerp(DIM_REACH, FULL_REACH, light) * view.scale
        scope.drawPath(
            outline,
            Brush.radialGradient(colors.lamplight.map { it.toned(tone) }, lamp, reach),
            alpha = shown
        )
    }

    private fun Color.toned(tone: Float): Color =
        if (tone > 0f) lerp(this, Color.White, tone) else lerp(this, colors.ink, -tone)

    private fun Interior.wall(side: Side) {
        val isOuter = side.isOuter()
        val height = if (room == Room.Garden) FENCE else if (isOuter) WALL_HEIGHT else THRESHOLD
        fun at(along: Float, up: Float): Offset {
            val point =
                side.from + (side.to - side.from) * along + side.outwards * (leaning * height * up)
            return view.project(point, lift + standing * height * up)
        }
        face(
            listOf(at(0f, 0f), at(1f, 0f), at(1f, 1f), at(0f, 1f)),
            if (side.isOnTheLeft()) TOP else RIGHT / 2
        )
        if (!isOuter) return
        val length = (side.to - side.from).getDistance()
        val posts = (length / 0.5f).toInt()
        (0..posts).forEach { line(at(it / posts.toFloat(), 0f), at(it / posts.toFloat(), 1f)) }
        if (room != Room.Garden) listOf(0.3f, 0.65f, 1f).forEach { line(at(0f, it), at(1f, it)) }
    }

    private fun Side.isOuter(): Boolean =
        from.x == to.x && (from.x == 0f || from.x == HOUSE_WIDTH) ||
                from.y == to.y && (from.y == 0f || from.y == HOUSE_DEPTH)

    private fun Interior.flooring() {
        fun at(x: Float, y: Float) =
            view.project(
                Offset(
                    room.floor.left + room.floor.width * x,
                    room.floor.top + room.floor.height * y
                ), lift
            )
        when (room.flooring) {
            Flooring.Gravel -> Unit
            Flooring.Boards -> (1..5).forEach { line(at(it / 6f, 0f), at(it / 6f, 1f)) }
            Flooring.Tiles -> (1..4).forEach {
                line(at(it / 5f, 0f), at(it / 5f, 1f)); line(
                at(
                    0f,
                    it / 5f
                ), at(1f, it / 5f)
            )
            }

            Flooring.Mats -> {
                line(at(0.5f, 0f), at(0.5f, 1f))
                listOf(1 / 3f, 2 / 3f).forEach { line(at(0f, it), at(0.5f, it)) }
                line(at(0.5f, 0.5f), at(1f, 0.5f))
            }
        }
    }

    private fun Interior.block(block: Block, isLantern: Boolean) {
        val top = block.foot.corners().map { view.project(it, lift + block.height * standing) }
        val shine = if (isLantern) light else 0f
        block.foot.sides().filter { view.isTowardsViewer(it.outwards) }.forEach { side ->
            val corners = listOf(
                view.project(side.from, lift),
                view.project(side.to, lift),
                view.project(side.to, lift + block.height * standing),
                view.project(side.from, lift + block.height * standing),
            )
            face(corners, if (side.isOnTheLeft()) LEFT else RIGHT)
            if (shine > 0f) scope.drawPath(outlineOf(corners), colors.flame, alpha = shine)
        }
        face(top, TOP)
        if (shine > 0f) scope.drawPath(outlineOf(top), colors.flame, alpha = shine * 0.8f)
    }

    private fun Interior.halo() {
        if (light <= 0f) return
        val radius = view.scale * 1.5f
        val fade = Brush.radialGradient(
            listOf(
                colors.glow.copy(alpha = 0.5f * light),
                colors.glow.copy(alpha = 0f)
            ), lamp, radius
        )
        scope.drawCircle(fade, radius, lamp)
    }

    private fun Interior.garden() {
        val leaf = lerp(lerp(ember, colors.ink, 0.3f), colors.glow, light)
        val foot = view.project(Offset(1f, 0.95f), lift)
        listOf(
            Offset(1.8f, 1.7f) to 0.3f,
            Offset(2.4f, 1.55f) to 0.22f,
            Offset(2.9f, 1.8f) to 0.26f
        ).forEach { (place, size) ->
            val stone = List(6) { place + Offset(cos(it * 1.047f), sin(it * 1.047f)) * size }
            face(stone.map { view.project(it, lift) }, TOP)
        }
        scope.drawPaperTree(
            path,
            foot,
            view.scale * WALL_HEIGHT * standing,
            leaf,
            lerp(leaf, dusk, 0.45f),
            colors.ink
        )
    }

    private fun Interior.outline() {
        val width = 2.5f * scope.density
        val edge = outlineOf(room.floor.corners().map { view.project(it, lift) })
        scope.drawPath(
            edge,
            colors.flame,
            alpha = lift / LIFT,
            style = Stroke(width, join = StrokeJoin.Round)
        )
    }

    private fun line(from: Offset, to: Offset) =
        scope.drawLine(colors.ink, from, to, scope.density, alpha = 0.26f)

    private fun outlineOf(corners: List<Offset>): Path = path.apply {
        rewind()
        corners.forEachIndexed { index, corner ->
            if (index == 0) moveTo(
                corner.x,
                corner.y
            ) else lineTo(corner.x, corner.y)
        }
        close()
    }
}
