package com.kvrae.easykitchen.presentation.diet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import java.util.Locale

/**
 * Localized version of [DietProfile.summary], e.g. "Vegetarian · no gluten, tree nuts".
 * Empty when the profile has no diet and nothing to avoid.
 */
@Composable
fun DietProfile.summaryText(): String = summaryText(LocalContext.current)

fun DietProfile.summaryText(context: Context): String {
    val locale = Locale.getDefault()
    val parts = listOfNotNull(
        context.getString(diet.labelRes).takeIf { diet != DietType.NONE },
        avoid.takeIf { it.isNotEmpty() }?.let { items ->
            context.getString(
                R.string.kitchen_diet_summary_avoid,
                items.joinToString(", ") { context.getString(it.labelRes).lowercase(locale) }
            )
        }
    )
    return parts.joinToString(" · ")
}
