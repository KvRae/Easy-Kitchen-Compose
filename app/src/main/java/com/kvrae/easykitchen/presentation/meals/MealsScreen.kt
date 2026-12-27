package com.kvrae.easykitchen.presentation.meals

import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardRow
import com.kvrae.easykitchen.utils.SHARE_RECIPE_ROUTE
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeGridSkeleton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.recipeColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.diet.DietFilterBanner
import com.kvrae.easykitchen.presentation.diet.summaryText
import com.kvrae.easykitchen.presentation.meals.components.FilterBottomSheet
import com.kvrae.easykitchen.presentation.meals.components.MealSearchBar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeTile
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import org.koin.androidx.compose.koinViewModel

/** Browse and search every recipe: search, one-tap categories, advanced filters, grid of tiles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealsScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
) {
    val viewModel = koinViewModel<MealsViewModel>()
    val mealState by viewModel.mealState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val currentFilter by viewModel.currentFilter.collectAsState()
    val filterOptions by viewModel.filterOptions.collectAsState()
    val savedIds by viewModel.savedMealIds.collectAsState()
    val dietProfile by viewModel.dietProfile.collectAsState()
    val dietFilterEnabled by viewModel.dietFilterEnabled.collectAsState()
    val hiddenByDiet by viewModel.hiddenByDiet.collectAsState()
    var showFilterSheet by remember { mutableStateOf(false) }
    val hasFilters = viewModel.hasActiveFilters()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val searchAndCategories: @Composable (Modifier, Modifier) -> Unit = { searchModifier, chipsModifier ->
            MealSearchBar(
                modifier = searchModifier,
                searchQuery = currentFilter.searchQuery,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onFilterClick = { showFilterSheet = true },
                hasActiveFilters = currentFilter.areas.isNotEmpty() || currentFilter.categories.size > 1
            )

            // One-tap categories; the sheet still handles several categories, cuisines and sorting.
            if (filterOptions.availableCategories.isNotEmpty()) {
                LazyRow(
                    modifier = chipsModifier,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "all") {
                        CategoryChip(stringResource(R.string.recipes_all), selected = currentFilter.categories.isEmpty() && !currentFilter.communityOnly) {
                            viewModel.applyFilter(currentFilter.copy(categories = emptySet(), communityOnly = false))
                        }
                    }
                    if (filterOptions.hasCommunityRecipes) {
                        item(key = "community") {
                            CategoryChip(stringResource(R.string.community_chip), currentFilter.communityOnly) {
                                viewModel.applyFilter(currentFilter.copy(communityOnly = !currentFilter.communityOnly))
                            }
                        }
                    }
                    items(filterOptions.availableCategories, key = { it }) { category ->
                        val selected = category in currentFilter.categories
                        CategoryChip(LocalRecipeTexts.current.category(category), selected) {
                            viewModel.applyFilter(
                                currentFilter.copy(categories = if (selected) emptySet() else setOf(category))
                            )
                        }
                    }
                }
            }
        }
        // Side by side when the screen is short, so the recipes start higher up.
        if (isShortWindow()) {
            Row(verticalAlignment = Alignment.CenterVertically) { searchAndCategories(Modifier.weight(1f), Modifier.weight(1f)) }
        } else {
            searchAndCategories(Modifier, Modifier)
        }

        if (dietProfile.isActive) {
            DietFilterBanner(
                summary = dietProfile.summaryText(),
                enabled = dietFilterEnabled,
                hiddenCount = hiddenByDiet,
                onToggle = viewModel::setDietFilterEnabled,
            )
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = rememberPullToRefreshState(),
            onRefresh = viewModel::refresh,
            modifier = Modifier.weight(1f)
        ) {
            when (val state = mealState) {
                is MealState.Loading -> RecipeGridSkeleton()
                // Filtering down to nothing is reported as an error; show a friendly empty state instead.
                is MealState.Error -> if (hasFilters) {
                    NoMatches(onClear = viewModel::clearFilters)
                } else {
                    NoDataScreen(message = state.message.asString())
                }
                is MealState.Success -> LazyVerticalGrid(
                    columns = recipeColumns(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "count", span = { GridItemSpan(maxLineSpan) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                pluralStringResource(R.plurals.recipes_count, state.data.size, state.data.size),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasFilters) TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.recipes_clear)) }
                        }
                    }
                    if (currentFilter.communityOnly) {
                        item(key = "share", span = { GridItemSpan(maxLineSpan) }) {
                            KitchenCard {
                                CardRow(
                                    icon = R.drawable.food_icon_share_recipe,
                                    title = stringResource(R.string.community_share_title),
                                    subtitle = stringResource(R.string.community_empty_body),
                                    onClick = { navController.navigate(SHARE_RECIPE_ROUTE) }
                                )
                            }
                        }
                    }
                    items(state.data, key = { it.idResponse ?: it.hashCode() }) { meal ->
                        RecipeTile(
                            title = meal.strMeal,
                            image = meal.strMealThumb,
                            area = meal.strArea,
                            category = meal.strCategory,
                            author = meal.credit?.author,
                            isSaved = meal.idResponse in savedIds,
                            onToggleSave = { viewModel.toggleFavorite(meal) },
                            onClick = { meal.idResponse?.let { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/$it") } }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            currentFilter = currentFilter,
            availableCategories = filterOptions.availableCategories,
            availableAreas = filterOptions.availableAreas,
            onDismiss = { showFilterSheet = false },
            onApplyFilter = viewModel::applyFilter
        )
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
        ),
        border = null,
    )
}

@Composable
private fun NoMatches(onClear: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            // Pull to refresh only works on content that scrolls
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Rounded.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.recipes_no_match_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.recipes_no_match_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClear) { Text(stringResource(R.string.recipes_clear_filters)) }
    }
}
