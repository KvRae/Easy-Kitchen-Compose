package com.kvrae.easykitchen.presentation.filtered_meals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.PantryMatchResult
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.components.MealImageCoveredCard
import com.kvrae.easykitchen.presentation.miscellaneous.screens.CircularLoadingScreen
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilteredMealsScreen(
    navController: NavController,
    selectedIngredientNames: List<String>,
    categoryName: String? = null,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<FilteredMealsViewModel>()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    val filteredMealsState by viewModel.filteredMealsState.collectAsState()
    val exactMatches by viewModel.exactMatches.collectAsState()
    val partialMatches by viewModel.partialMatches.collectAsState()

    // Trigger filtering when screen loads
    LaunchedEffect(selectedIngredientNames, categoryName) {
        when {
            !categoryName.isNullOrBlank() -> viewModel.filterMealsByCategory(categoryName)
            selectedIngredientNames.isNotEmpty() -> viewModel.filterMealsByIngredients(
                selectedIngredientNames
            )

            else -> viewModel.filterMealsByCategory("")
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryName?.let { "Meals in $it" } ?: "Recipes Found",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        when (filteredMealsState) {
            is FilteredMealsState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularLoadingScreen()
                }
            }

            is FilteredMealsState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    NoDataScreen(
                        message = (filteredMealsState as FilteredMealsState.Error).message
                    )
                }
            }

            is FilteredMealsState.PantryMatches -> {
                PantryMatchesContent(
                    modifier = Modifier.padding(paddingValues),
                    result = (filteredMealsState as FilteredMealsState.PantryMatches).result,
                    onMealClick = { mealId -> navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/$mealId") },
                    onAddMissing = viewModel::addMissingToShoppingList,
                )
            }

            is FilteredMealsState.Success -> {
                val primaryTitle =
                    if (!categoryName.isNullOrBlank()) "Meals in $categoryName" else "Perfect Matches"
                val primarySubtitle =
                    if (!categoryName.isNullOrBlank()) "Fresh picks from $categoryName" else "Recipes with all your ingredients"
                FilteredMealsContent(
                    modifier = Modifier.padding(paddingValues),
                    exactMatches = exactMatches,
                    partialMatches = partialMatches,
                    onMealClick = { mealId ->
                        navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/$mealId")
                    },
                    primaryTitle = primaryTitle,
                    primarySubtitle = primarySubtitle
                )
            }
        }
    }
}

@Composable
fun FilteredMealsContent(
    exactMatches: List<MealResponse>,
    partialMatches: List<MealResponse>,
    onMealClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    primaryTitle: String = "Perfect Matches",
    primarySubtitle: String = "Recipes with all your ingredients"
) {
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val savedMealIds by mealsViewModel.savedMealIds.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Exact Matches Section
        if (exactMatches.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$primarySubtitle (${exactMatches.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                count = exactMatches.size,
                key = { index -> "exact_${exactMatches[index].idResponse ?: index}" }
            ) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    MealImageCoveredCard(
                        meal = exactMatches[index].asMealDetail(),
                        onMealClick = {
                            onMealClick(exactMatches[index].idResponse ?: "")
                        },
                        onFavoriteClick = {
                            mealsViewModel.toggleFavorite(exactMatches[index])
                        },
                        isFavorite = savedMealIds.contains(exactMatches[index].idResponse)
                    )
                }
            }
        }

        // Partial Matches Section
        if (partialMatches.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Other Suggestions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Recipes with some of your ingredients (${partialMatches.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                count = partialMatches.size,
                key = { index -> "partial_${partialMatches[index].idResponse ?: index}" }
            ) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    MealImageCoveredCard(
                        meal = partialMatches[index].asMealDetail(),
                        onMealClick = {
                            onMealClick(partialMatches[index].idResponse ?: "")
                        },
                        onFavoriteClick = {
                            mealsViewModel.toggleFavorite(partialMatches[index])
                        },
                        isFavorite = savedMealIds.contains(partialMatches[index].idResponse)
                    )
                }
            }
        }
    }
}

private data class MatchSection(
    val key: String,
    val title: String,
    val subtitle: String,
    val matches: List<MealMatch>,
)

@Composable
private fun PantryMatchesContent(
    result: PantryMatchResult,
    onMealClick: (String) -> Unit,
    onAddMissing: (MealMatch) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val savedMealIds by mealsViewModel.savedMealIds.collectAsState()
    val sections = listOf(
        MatchSection("ready", "Ready to cook", "You have everything you need", result.readyToCook),
        MatchSection(
            "almost",
            "Almost there",
            "Missing just 1–${MatchMealsToPantryUseCase.ALMOST_THERE_MAX} ingredients",
            result.almostThere
        ),
        MatchSection("more", "More ideas", "Uses some of your ingredients", result.moreIdeas),
    ).filter { it.matches.isNotEmpty() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sections.forEach { section ->
            item(key = "header_${section.key}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${section.subtitle} (${section.matches.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(
                count = section.matches.size,
                key = { index -> "${section.key}_${section.matches[index].meal.idResponse ?: index}" }
            ) { index ->
                val match = section.matches[index]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    MealImageCoveredCard(
                        meal = match.meal.asMealDetail(),
                        onMealClick = { onMealClick(match.meal.idResponse ?: "") },
                        onFavoriteClick = { mealsViewModel.toggleFavorite(match.meal) },
                        isFavorite = savedMealIds.contains(match.meal.idResponse)
                    )
                    if (match.missing.isNotEmpty()) {
                        MissingIngredientsRow(match = match, onAddMissing = { onAddMissing(match) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingIngredientsRow(match: MealMatch, onAddMissing: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Missing: " + match.missing.joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAddMissing) {
            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add to list")
        }
    }
}
