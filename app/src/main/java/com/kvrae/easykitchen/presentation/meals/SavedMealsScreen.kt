package com.kvrae.easykitchen.presentation.meals

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.recipeColumns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeTile
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/** Saved recipes as a grid; tapping the heart removes one, with Undo. */
@Composable
fun SavedMealsScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<SavedMealsViewModel>()
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val savedMeals by viewModel.savedMeals.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val texts = LocalRecipeTexts.current
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.recipes_saved_title),
                subtitle = if (savedMeals.isEmpty()) stringResource(R.string.recipes_saved_subtitle_empty)
                else pluralStringResource(R.plurals.recipes_count, savedMeals.size, savedMeals.size),
                onBack = { navController.popBackStack() }
            )
        }
    ) { padding ->
        if (savedMeals.isEmpty()) {
            NoDataScreen(
                modifier = Modifier.padding(padding),
                message = stringResource(R.string.recipes_saved_empty),
                subtitle = stringResource(R.string.recipes_saved_empty_hint),
                icon = Icons.Rounded.FavoriteBorder
            )
        } else {
            LazyVerticalGrid(
                columns = recipeColumns(),
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(savedMeals, key = { it.id ?: it.idTable }) { meal ->
                    RecipeTile(
                        title = meal.name,
                        image = meal.image,
                        area = meal.area,
                        category = meal.category,
                        isSaved = true,
                        onToggleSave = {
                            viewModel.remove(meal.id ?: "", onDone = mealsViewModel::refreshSavedMeals)
                            scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                val result = snackbar.showSnackbar(
                                    context.getString(R.string.recipes_removed, texts.meal(meal.name)),
                                    actionLabel = context.getString(R.string.recipes_undo)
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restore(meal, onDone = mealsViewModel::refreshSavedMeals)
                                }
                            }
                        },
                        onClick = { meal.id?.let { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/$it") } }
                    )
                }
            }
        }
    }
}
