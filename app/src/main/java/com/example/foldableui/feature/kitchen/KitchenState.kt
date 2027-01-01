package com.example.foldableui.feature.kitchen

import android.os.Bundle
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import com.example.foldableui.day.timeSpan
import kotlin.math.ceil

private const val MINUTE = 60f
internal val SERVINGS = 1..8

/** Where dinner has got to: what is gathered, which step it is at and how long that still takes. */
@Stable
class KitchenState(val recipe: Recipe = nasuDengaku) {

    var servings by mutableIntStateOf(2)
    var showsIngredients by mutableStateOf(false)
    var gathered by mutableStateOf(emptySet<Ingredient>())
        private set

    var index by mutableIntStateOf(0)
        private set
    var isServed by mutableStateOf(false)
        private set

    /** Seconds left for this step. */
    var remaining by mutableFloatStateOf(recipe.steps.first().seconds)
        private set
    var isRunning by mutableStateOf(false)
        private set
    private var length by mutableFloatStateOf(remaining)

    val step: Step get() = recipe.steps[index]
    val share: Float get() = remaining / length
    val isTimeUp: Boolean get() = remaining <= 0f

    val minutesLeft: Int
        get() = if (isServed) 0 else ceil(remaining / MINUTE).toInt() + recipe.steps.drop(index + 1)
            .sumOf { it.minutes }

    val ready: String
        get() = when {
            isServed -> "on the table"
            minutesLeft == 0 -> "ready to serve"
            else -> "ready in ${timeSpan(minutesLeft)}"
        }

    /** Dinner in a few words, for the tile on Today. */
    val progress: String
        get() = when {
            isServed -> ready
            index == 0 && share == 1f && !isRunning -> "tonight, $ready"
            else -> "${step.title.lowercase()}, $ready"
        }

    fun isDone(step: Int): Boolean = isServed || step < index

    /** What a step takes, in the right amounts: "3 tbsp white miso, 1 tbsp mirin". */
    fun needed(step: Int): String =
        recipe.steps[step].uses.joinToString {
            "${it.amountFor(servings)} ${
                it.nameFor(servings).lowercase()
            }"
        }

    fun gather(ingredient: Ingredient) {
        gathered = if (ingredient in gathered) gathered - ingredient else gathered + ingredient
    }

    /** Turns to [step] and sets its timer. The step that is already on goes on undisturbed. */
    fun goTo(step: Int) {
        if (step == index && !isServed) return
        index = step
        isServed = false
        isRunning = false
        length = recipe.steps[step].seconds
        remaining = length
    }

    /** The step after this one, then dinner, and then the whole recipe once more. */
    fun next() {
        when {
            isServed -> goTo(0)
            index < recipe.steps.lastIndex -> goTo(index + 1)
            else -> {
                isRunning = false
                isServed = true
            }
        }
    }

    fun back() = goTo(if (isServed) index else (index - 1).coerceAtLeast(0))

    fun startOrPause() {
        isRunning = !isRunning && !isTimeUp
    }

    /** Once the time is up, one more minute is a new timer that starts at once. */
    fun addMinute() {
        if (isTimeUp) {
            length = MINUTE
            isRunning = true
        }
        remaining += MINUTE
        length = maxOf(length, remaining)
    }

    fun advance(seconds: Float) {
        if (!isRunning) return
        remaining = (remaining - seconds).coerceAtLeast(0f)
        if (isTimeUp) isRunning = false
    }

    companion object {
        val Saver: Saver<KitchenState, Bundle> = Saver(
            save = { kitchen ->
                val ingredients = kitchen.recipe.ingredients
                Bundle().apply {
                    putInt("servings", kitchen.servings)
                    putBoolean("showsIngredients", kitchen.showsIngredients)
                    putIntArray("gathered", kitchen.gathered.map(ingredients::indexOf).toIntArray())
                    putInt("index", kitchen.index)
                    putBoolean("isServed", kitchen.isServed)
                    putFloat("remaining", kitchen.remaining)
                    putFloat("length", kitchen.length)
                    putBoolean("isRunning", kitchen.isRunning)
                }
            },
            restore = { saved ->
                KitchenState().apply {
                    servings = saved.getInt("servings")
                    showsIngredients = saved.getBoolean("showsIngredients")
                    gathered = saved.getIntArray("gathered")
                        ?.map(recipe.ingredients::get).orEmpty().toSet()
                    index = saved.getInt("index")
                    isServed = saved.getBoolean("isServed")
                    remaining = saved.getFloat("remaining")
                    length = saved.getFloat("length")
                    isRunning = saved.getBoolean("isRunning")
                }
            },
        )
    }
}
