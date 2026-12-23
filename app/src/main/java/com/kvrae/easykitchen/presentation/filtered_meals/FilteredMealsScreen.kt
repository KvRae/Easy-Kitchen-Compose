package com.kvrae.easykitchen.presentation.filtered_meals

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.recipeColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.PantryMatchResult
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardBadge
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeTile
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.presentation.miscellaneous.kit.SectionHeader
import com.kvrae.easykitchen.presentation.miscellaneous.screens.CircularLoadingScreen
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.UiText
import org.koin.androidx.compose.koinViewModel

/** Recipes for a category, or what you can cook from chosen/pantry ingredients. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilteredMealsScreen(
    navController: NavController,
    selectedIngredientNames: List<String>,
    categoryName: String? = null,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<FilteredMealsViewModel>()
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val savedIds by mealsViewModel.savedMealIds.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context)) }
    }
    val state by viewModel.filteredMealsState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val exactMatches by viewModel.exactMatches.collectAsState()
    val partialMatches by viewModel.partialMatches.collectAsState()

    LaunchedEffect(selectedIngredientNames, categoryName) {
        when {
            !categoryName.isNullOrBlank() -> viewModel.filterMealsByCategory(categoryName)
            selectedIngredientNames.isNotEmpty() -> viewModel.filterMealsByIngredients(selectedIngredientNames)
            else -> viewModel.filterMealsByCategory("")
        }
    }

    val texts = LocalRecipeTexts.current
    val byCategory = !categoryName.isNullOrBlank()
    val title = if (byCategory) texts.category(categoryName) else stringResource(R.string.recipes_what_you_can_cook)
    val subtitle = when {
        byCategory -> stringResource(R.string.recipes_in_category)
        selectedIngredientNames.size <= 3 -> stringResource(
            R.string.recipes_with_ingredients,
            selectedIngredientNames.joinToString(", ") { texts.ingredient(it).lowercase() }
        )
        else -> pluralStringResource(
            R.plurals.recipes_with_n_ingredients,
            selectedIngredientNames.size,
            selectedIngredientNames.size
        )
    }
    val open: (String?) -> Unit = { id -> if (!id.isNullOrBlank()) navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/$id") }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { ScreenHeader(title = title, subtitle = subtitle, onBack = { navController.popBackStack() }) }
    ) { padding ->
        val body = Modifier
            .padding(padding)
            .fillMaxSize()
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = body
        ) {
            when (val s = state) {
                is FilteredMealsState.Loading -> CircularLoadingScreen(modifier = Modifier.fillMaxSize())
                is FilteredMealsState.Error -> NoDataScreen(
                    message = stringResource(R.string.recipes_no_recipes_found),
                    subtitle = s.message.asString(),
                    icon = Icons.Rounded.RestaurantMenu
                )
                is FilteredMealsState.PantryMatches -> RecipeGrid(Modifier.fillMaxSize()) {
                    pantrySections(
                        result = s.result,
                        savedIds = savedIds,
                        onOpen = open,
                        onToggleSave = mealsViewModel::toggleFavorite,
                        onAddMissing = viewModel::addMissingToShoppingList
                    )
                }
                is FilteredMealsState.Success -> RecipeGrid(Modifier.fillMaxSize()) {
                    section(
                        key = "exact",
                        icon = if (byCategory) Icons.Rounded.Category else Icons.Rounded.Verified,
                        title = if (byCategory) UiText.Plural(R.plurals.recipes_count, exactMatches.size)
                        else UiText.Res(R.string.recipes_uses_all),
                        subtitle = null,
                        meals = exactMatches,
                        savedIds = savedIds,
                        onOpen = open,
                        onToggleSave = mealsViewModel::toggleFavorite,
                    )
                    section(
                        key = "partial",
                        icon = Icons.Rounded.Lightbulb,
                        title = UiText.Res(R.string.recipes_uses_some),
                        subtitle = null,
                        meals = partialMatches,
                        savedIds = savedIds,
                        onOpen = open,
                        onToggleSave = mealsViewModel::toggleFavorite,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeGrid(modifier: Modifier, content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = recipeColumns(),
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

private fun LazyGridScope.header(key: String, icon: ImageVector, title: UiText, subtitle: UiText?) {
    item(key = "h_$key", span = { GridItemSpan(maxLineSpan) }) {
        SectionHeader(
            icon = icon,
            title = title.asString(),
            subtitle = subtitle?.asString(),
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

private fun LazyGridScope.section(
    key: String,
    icon: ImageVector,
    title: UiText,
    subtitle: UiText?,
    meals: List<MealResponse>,
    savedIds: Set<String>,
    onOpen: (String?) -> Unit,
    onToggleSave: (MealResponse) -> Unit,
) {
    if (meals.isEmpty()) return
    header(key, icon, title, subtitle)
    items(meals, key = { "${key}_${it.idResponse}" }) { meal ->
        RecipeTile(
            title = meal.strMeal,
            image = meal.strMealThumb,
            area = meal.strArea,
            category = meal.strCategory,
            isSaved = meal.idResponse in savedIds,
            onToggleSave = { onToggleSave(meal) },
            onClick = { onOpen(meal.idResponse) }
        )
    }
}

private fun LazyGridScope.pantrySections(
    result: PantryMatchResult,
    savedIds: Set<String>,
    onOpen: (String?) -> Unit,
    onToggleSave: (MealResponse) -> Unit,
    onAddMissing: (MealMatch) -> Unit,
) {
    listOf(
        Triple(
            "ready",
            Icons.Rounded.Check to UiText.Res(R.string.recipes_ready_to_cook),
            UiText.Res(R.string.recipes_have_everything) to result.readyToCook
        ),
        Triple(
            "almost",
            Icons.Rounded.ShoppingCart to UiText.Res(R.string.recipes_almost_there),
            UiText.Res(R.string.recipes_almost_there_sub, MatchMealsToPantryUseCase.ALMOST_THERE_MAX) to result.almostThere
        ),
        Triple(
            "more",
            Icons.Rounded.AutoAwesome to UiText.Res(R.string.recipes_more_ideas),
            UiText.Res(R.string.recipes_more_ideas_sub) to result.moreIdeas
        ),
    ).forEach { (key, head, body) ->
        val (icon, title) = head
        val (subtitle, matches) = body
        if (matches.isEmpty()) return@forEach
        header(key, icon, title, subtitle)
        items(matches, key = { "${key}_${it.meal.idResponse}" }) { match ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RecipeTile(
                    title = match.meal.strMeal,
                    image = match.meal.strMealThumb,
                    area = match.meal.strArea,
                    category = match.meal.strCategory,
                    badge = if (match.missing.isEmpty()) {
                        CardBadge(stringResource(R.string.recipes_badge_ready), Icons.Rounded.Check, strong = true)
                    } else {
                        CardBadge(stringResource(R.string.recipes_badge_missing, match.missing.size), Icons.Rounded.ShoppingCart)
                    },
                    isSaved = match.meal.idResponse in savedIds,
                    onToggleSave = { onToggleSave(match.meal) },
                    onClick = { onOpen(match.meal.idResponse) }
                )
                if (match.missing.isNotEmpty()) MissingRow(match) { onAddMissing(match) }
            }
        }
    }
}

/** What the recipe still needs, with a one-tap "add to shopping list". */
@Composable
private fun MissingRow(match: MealMatch, onAdd: () -> Unit) {
    val texts = LocalRecipeTexts.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.recipes_needs, match.missing.joinToString(", ") { texts.ingredient(it).lowercase() }),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        IconButton(onClick = onAdd, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Rounded.AddShoppingCart,
                contentDescription = stringResource(R.string.recipes_add_missing_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(20.dp)
            )
        }
    }
}
