package com.example.foldableui.feature.kirigami

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.fold.foldForHinge
import com.example.foldableui.ui.theme.Sheet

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
    var sheet by mutableStateOf(Sheet.Violet)
    private var lastAngle: Float? = null

    internal fun cut(cut: Cut) = change(design.copy(name = "Your own cut", cuts = design.cuts + cut))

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

    /** Opens and closes the paper along with the device, from the moment its hinge begins to move. */
    fun bend(degrees: Float) {
        val hasMoved = lastAngle != null && lastAngle != degrees
        lastAngle = degrees
        if (hasMoved) open = 1f - foldForHinge(degrees)
    }

    private fun change(next: Design) {
        past = past + design
        future = emptyList()
        design = next
    }
}
