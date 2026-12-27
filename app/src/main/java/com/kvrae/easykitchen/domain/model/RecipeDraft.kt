package com.kvrae.easykitchen.domain.model

import com.kvrae.easykitchen.data.remote.dto.ShareRecipeRequest
import com.kvrae.easykitchen.data.remote.dto.SharedIngredient
import com.kvrae.easykitchen.data.remote.dto.SharedRecipe
import kotlinx.serialization.Serializable

/** Lines keep their [id] while others are added or removed, so that the fields on screen stay with their text. */
@Serializable
data class IngredientLine(val id: Int, val name: String = "", val measure: String = "")

@Serializable
data class StepLine(val id: Int, val text: String = "")

/** A recipe that the user is writing to share. The limits are the server's. */
@Serializable
data class RecipeDraft(
    val name: String = "",
    val ingredients: List<IngredientLine> = listOf(IngredientLine(0), IngredientLine(1)),
    val steps: List<StepLine> = listOf(StepLine(0), StepLine(1)),
    val servings: String = "",
    val minutes: String = "",
    /** A refused recipe that this one takes the place of. */
    val replaces: String? = null,
) {
    enum class Missing { NAME, INGREDIENTS, STEPS }

    private val filledIngredients get() = ingredients.filter { it.name.isNotBlank() }
    private val filledSteps get() = steps.filter { it.text.isNotBlank() }

    val isBlank get() = name.isBlank() && ingredients.all { it.name.isBlank() && it.measure.isBlank() } && filledSteps.isEmpty()

    val missing: Set<Missing>
        get() = buildSet {
            if (name.trim().length < MIN_NAME) add(Missing.NAME)
            // An amount without a name would be lost
            if (filledIngredients.isEmpty() || ingredients.any { it.name.isBlank() && it.measure.isNotBlank() }) add(Missing.INGREDIENTS)
            if (filledSteps.isEmpty()) add(Missing.STEPS)
        }

    val canAddIngredient get() = ingredients.size < MAX_INGREDIENTS
    val canAddStep get() = steps.size < MAX_STEPS

    fun withIngredient(line: IngredientLine) = copy(ingredients = ingredients.map { if (it.id == line.id) line else it })
    fun withStep(line: StepLine) = copy(steps = steps.map { if (it.id == line.id) line else it })
    fun addIngredient() = if (canAddIngredient) copy(ingredients = ingredients + IngredientLine(nextId(ingredients.map { it.id }))) else this
    fun addStep() = if (canAddStep) copy(steps = steps + StepLine(nextId(steps.map { it.id }))) else this
    fun removeIngredient(id: Int) = copy(ingredients = ingredients.filterNot { it.id == id })
    fun removeStep(id: Int) = copy(steps = steps.filterNot { it.id == id })

    /** Only for after the user has agreed to share it with everyone. */
    fun toRequest(language: String) = ShareRecipeRequest(
        name = name.trim(),
        ingredients = filledIngredients.map { SharedIngredient(it.name.trim(), it.measure.trim()) },
        steps = filledSteps.map { it.text.trim() },
        language = language,
        consent = true,
        servings = servings.toIntOrNull()?.takeIf { it in 1..MAX_SERVINGS },
        minutes = minutes.toIntOrNull()?.takeIf { it in 1..MAX_MINUTES },
    )

    companion object {
        const val MIN_NAME = 3
        const val MAX_NAME = 80
        const val MAX_INGREDIENT = 80
        const val MAX_MEASURE = 60
        const val MAX_STEP = 1000
        const val MAX_INGREDIENTS = 20
        const val MAX_STEPS = 30
        const val MAX_SERVINGS = 50
        const val MAX_MINUTES = 2880

        private fun nextId(ids: List<Int>) = (ids.maxOrNull() ?: -1) + 1

        /** Digits of any keyboard as 0-9, without going over [max]. */
        fun number(typed: String, max: Int): String {
            val digits = typed.filter(Char::isDigit).map { Character.getNumericValue(it) }.joinToString("").trimStart('0').take(6)
            return digits.toIntOrNull()?.coerceAtMost(max)?.toString().orEmpty()
        }

        /** To correct a refused recipe. */
        fun from(recipe: SharedRecipe) = RecipeDraft(
            name = recipe.name,
            ingredients = recipe.ingredients.mapIndexed { index, it -> IngredientLine(index, it.name, it.measure) },
            steps = recipe.steps.mapIndexed { index, it -> StepLine(index, it) },
            servings = recipe.servings?.toString().orEmpty(),
            minutes = recipe.minutes?.toString().orEmpty(),
            replaces = recipe.id,
        )
    }
}
