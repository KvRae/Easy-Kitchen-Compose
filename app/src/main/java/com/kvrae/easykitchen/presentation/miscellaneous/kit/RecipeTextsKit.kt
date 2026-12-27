package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.data.repository.RecipeTextsRepository
import com.kvrae.easykitchen.domain.model.RecipeTexts
import org.koin.compose.koinInject

/** Recipe texts in the app's language. Use it for every recipe or ingredient text on screen. */
val LocalRecipeTexts = compositionLocalOf { RecipeTexts.English }

/** Provides [LocalRecipeTexts], and tries again when the phone is back online or has new recipes. */
@Composable
fun ProvideRecipeTexts(isOnline: Boolean, content: @Composable () -> Unit) {
    val repository = koinInject<RecipeTextsRepository>()
    val texts by repository.texts.collectAsState()
    val language = LocalConfiguration.current.locales[0].language
    LaunchedEffect(language, isOnline) { repository.use(language) }
    val meals = koinInject<MealRepository>()
    LaunchedEffect(language) { meals.downloads.collect { repository.refresh(language) } }
    CompositionLocalProvider(LocalRecipeTexts provides texts, content = content)
}
