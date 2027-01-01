package com.example.foldableui.feature.kirigami

import android.os.Bundle
import androidx.compose.ui.geometry.Offset

/**
 * Designs that follow from each other share most of their cuts. Each cut is written once and the designs
 * only count them, because Android closes an app that saves too much.
 */
internal fun List<Design>.toBundle(): Bundle {
    val cuts = flatMap { it.cuts }.distinct()
    val numbers = cuts.withIndex().associate { (number, cut) -> cut to number }
    val corners = cuts.flatMap { it.outline }
    return Bundle().apply {
        putFloatArray("across", corners.map { it.x }.toFloatArray())
        putFloatArray("along", corners.map { it.y }.toFloatArray())
        putIntArray("cornersOfCuts", cuts.map { it.outline.size }.toIntArray())
        putStringArray("names", map { it.name }.toTypedArray())
        putIntArray("layers", map { it.layers }.toIntArray())
        putIntArray("cuts", flatMap { it.cuts }.map(numbers::getValue).toIntArray())
        putIntArray("cutsOfDesigns", map { it.cuts.size }.toIntArray())
    }
}

internal fun Bundle.toDesigns(): List<Design> {
    val corners = floats("across").zip(floats("along"), ::Offset)
    val cuts = corners.dealt(ints("cornersOfCuts")).map(::Cut)
    val cutsOfDesigns = ints("cuts").map(cuts::get).dealt(ints("cutsOfDesigns"))
    val names = getStringArray("names").orEmpty()
    val layers = ints("layers")
    return cutsOfDesigns.mapIndexed { index, its -> Design(names[index], layers[index], its) }
}

private fun Bundle.ints(key: String): List<Int> = getIntArray(key)?.toList().orEmpty()

private fun Bundle.floats(key: String): List<Float> = getFloatArray(key)?.toList().orEmpty()

/** Splits this into lists that are as long as the [sizes] say. */
private fun <T> List<T>.dealt(sizes: List<Int>): List<List<T>> {
    val rest = iterator()
    return sizes.map { size -> List(size) { rest.next() } }
}
