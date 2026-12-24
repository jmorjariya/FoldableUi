package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.fold.openForHinge
import com.example.foldableui.ui.theme.Sheet
import kotlin.math.abs

/** Degrees that a hinge moves by itself, while somebody taps on one half of the device. */
private const val TREMBLE = 4f

/** The sheet being cut, everything that can be undone, and how far the sheet is open. */
@Stable
class KirigamiState {

    internal var design by mutableStateOf(patterns.first())
        private set
    private var past by mutableStateOf(emptyList<Design>())
    private var future by mutableStateOf(emptyList<Design>())
    private var pattern = 0

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    /** From a folded packet (0) to a sheet that lies flat (1). */
    var open by mutableFloatStateOf(1f)
        private set
    var sheet by mutableStateOf(Sheet.Violet)

    /** The last reading of the hinge, and where it stood when it was last left alone. Null while it moves the paper. */
    private var angle: Float? = null
    private var rest: Float? = null

    internal fun cut(cut: Cut) =
        change(design.copy(name = "Your own cut", cuts = design.cuts + cut))

    fun fold(layers: Int) {
        if (layers != design.layers) change(design.copy(layers = layers))
    }

    fun newSheet() = change(Design("Blank sheet", design.layers, cuts = emptyList()))

    fun nextPattern() {
        pattern = (pattern + 1) % patterns.size
        change(patterns[pattern])
    }

    fun undo() {
        val before = past.lastOrNull() ?: return
        future = future + design
        past = past.dropLast(1)
        design = before
    }

    fun redo() {
        val after = future.lastOrNull() ?: return
        past = past + design
        future = future.dropLast(1)
        design = after
    }

    /** Opens the sheet by hand. It stays that way until the hinge really moves. */
    fun pullOpen(share: Float) {
        open = share
        rest = angle
    }

    /** Opens and closes the paper along with the device, from the moment its hinge does more than tremble. */
    fun bend(degrees: Float) {
        if (angle == null) rest = degrees
        angle = degrees
        if (rest?.let { abs(degrees - it) < TREMBLE } == true) return
        rest = null
        open = openForHinge(degrees)
    }

    private fun change(next: Design) {
        past = past + design
        future = emptyList()
        design = next
    }
}
