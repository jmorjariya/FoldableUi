package com.example.foldableui.feature.kitchen

import androidx.compose.runtime.Immutable

private const val HALF = 0.5f
private const val SECONDS_IN_MINUTE = 60f

/** Something to buy. Whatever is counted rather than measured has no [unit]. */
@Immutable
data class Ingredient(private val name: String, val perServing: Float, val unit: String = "") {

    fun nameFor(servings: Int): String =
        if (unit.isEmpty() && perServing * servings > 1f) "${name}s" else name

    /** "1½ tbsp". Every recipe here is written in whole and half measures. */
    fun amountFor(servings: Int): String {
        val amount = perServing * servings
        val whole = amount.toInt().takeIf { it > 0 }?.toString().orEmpty()
        val half = if (amount % 1f >= HALF) "½" else ""
        return "$whole$half $unit".trim()
    }
}

@Immutable
data class Step(
    val title: String,
    val minutes: Int,
    val text: String,
    val uses: List<Ingredient> = emptyList()
) {
    val seconds: Float get() = minutes * SECONDS_IN_MINUTE
}

@Immutable
data class Recipe(
    val name: String,
    val detail: String,
    val ingredients: List<Ingredient>,
    val steps: List<Step>
)

private val aubergine = Ingredient("Aubergine", perServing = 1f)
private val miso = Ingredient("White miso", perServing = 1.5f, "tbsp")
private val mirin = Ingredient("Mirin", perServing = 0.5f, "tbsp")
private val sake = Ingredient("Sake", perServing = 0.5f, "tbsp")
private val sugar = Ingredient("Sugar", perServing = 0.5f, "tbsp")
private val oil = Ingredient("Light oil", perServing = 0.5f, "tbsp")
private val sesame = Ingredient("Toasted sesame", perServing = 0.5f, "tsp")

val nasuDengaku = Recipe(
    name = "Nasu dengaku",
    detail = "Aubergine under a miso glaze",
    ingredients = listOf(aubergine, miso, mirin, sake, sugar, oil, sesame),
    steps = listOf(
        Step(
            "Halve and score",
            8,
            "Cut the aubergines in half lengthways. Score the flesh in a grid, but not the skin.",
            listOf(aubergine)
        ),
        Step(
            "Roast",
            15,
            "Brush the cut sides with oil. Roast them face down at 200° until they are soft.",
            listOf(oil)
        ),
        Step(
            "Stir the glaze",
            5,
            "Warm everything for the glaze on a low heat, and stir until it shines.",
            listOf(miso, mirin, sake, sugar)
        ),
        Step(
            "Grill",
            4,
            "Turn the aubergines over, spread the glaze on them and grill until it bubbles."
        ),
        Step("Rest", 3, "Let them cool a little, then scatter the sesame on top.", listOf(sesame)),
    ),
)
