package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.domain.model.RecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * Text produced outside the UI (ViewModels, mappers) that must follow the app language.
 * ViewModels emit a [UiText]; the screen turns it into a string with [asString], so a language
 * switch is picked up and unit tests can compare values without Android resources.
 */
sealed interface UiText {
    /** Text that is not translated, e.g. a server message. */
    data class Raw(val value: String) : UiText

    /** English recipe texts, shown in the app's language when there is a translation. */
    data class Ingredient(val english: String) : UiText
    data class Area(val english: String) : UiText
    data class Category(val english: String) : UiText

    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText {
        constructor(@StringRes id: Int, vararg args: Any) : this(id, args.toList())
    }

    data class Plural(@PluralsRes val id: Int, val count: Int, val args: List<Any> = listOf(count)) : UiText

    @Composable
    fun asString(): String = when (this) {
        is Raw -> value
        is Ingredient -> LocalRecipeTexts.current.ingredient(english)
        is Area -> LocalRecipeTexts.current.area(english)
        is Category -> LocalRecipeTexts.current.category(english)
        is Res -> stringResource(id, *args.map { it.resolveArg() }.toTypedArray())
        is Plural -> pluralStringResource(id, count, *args.map { it.resolveArg() }.toTypedArray())
    }

    fun asString(context: Context, texts: RecipeTexts = RecipeTexts.English): String = when (this) {
        is Raw -> value
        is Ingredient -> texts.ingredient(english)
        is Area -> texts.area(english)
        is Category -> texts.category(english)
        is Res -> context.getString(id, *args.map { it.resolveArg(context, texts) }.toTypedArray())
        is Plural -> context.resources.getQuantityString(id, count, *args.map { it.resolveArg(context, texts) }.toTypedArray())
    }
}

/** Arguments may themselves be UiText (e.g. a translated slot name inside a sentence). */
@Composable
private fun Any.resolveArg(): Any = if (this is UiText) asString() else this

private fun Any.resolveArg(context: Context, texts: RecipeTexts): Any = if (this is UiText) asString(context, texts) else this
