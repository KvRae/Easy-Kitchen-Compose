package com.kvrae.easykitchen.presentation.home

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ActionTile
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardRow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardDivider
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import com.kvrae.easykitchen.presentation.nutrition.NutritionTodayCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePhoto
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HomeSkeleton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MealFilter
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.presentation.diet.summaryText
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardBadge
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.SectionHeader
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.COOK_MODE_ROUTE
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import com.kvrae.easykitchen.utils.MAIN_MEALS_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PANTRY_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PLAN_ROUTE
import com.kvrae.easykitchen.utils.Screen
import com.kvrae.easykitchen.utils.UiText
import org.koin.androidx.compose.koinViewModel
import java.util.Calendar

/** Space between a section title and its recipes: tighter than between sections, so they read as one. */
private val SECTION_GAP = 12.dp

/**
 * Home is ordered by what the user can act on right now: today's plan, what to cook from the
 * pantry (expiring items first), what other users shared, recipes they liked, saved ones, then ideas. Browsing and
 * search live in the Meals tab, so Home only links there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    onOpenTab: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<HomeViewModel>()
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val homeState by viewModel.homeState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val dashboard by viewModel.dashboard.collectAsState()
    val userLocation by viewModel.userLocation.collectAsState()
    val savedIds by mealsViewModel.savedMealIds.collectAsState()

    PullToRefreshBox(
        modifier = Modifier.statusBarsPadding(),
        isRefreshing = isRefreshing,
        state = rememberPullToRefreshState(),
        onRefresh = viewModel::refresh
    ) {
        when (val state = homeState) {
            is HomeState.Loading -> HomeSkeleton()
            is HomeState.Success -> HomeContent(
                modifier = modifier,
                meals = state.meals,
                dashboard = dashboard,
                area = userLocation?.cuisineArea?.takeIf { it.isNotBlank() && !it.equals("Unknown", true) },
                savedIds = savedIds,
                actions = HomeActions(
                    openMeal = { id ->
                        if (!id.isNullOrBlank()) {
                            viewModel.onMealViewed(id)
                            navController.navigate("${Screen.MealDetailsScreen.route}/$id")
                        }
                    },
                    toggleSave = { meal -> mealsViewModel.toggleFavorite(meal) },
                    cook = { id -> navController.navigate("$COOK_MODE_ROUTE/$id") },
                    openMeals = { onOpenTab(MAIN_MEALS_ROUTE) },
                    openCommunity = {
                        mealsViewModel.applyFilter(MealFilter(communityOnly = true))
                        onOpenTab(MAIN_MEALS_ROUTE)
                    },
                    open = { route ->
                        // Plan and Pantry are tabs now: switch to them rather than stacking a copy.
                        when (route) {
                            Screen.MealPlannerScreen.route -> onOpenTab(MAIN_PLAN_ROUTE)
                            Screen.BasketScreen.route -> onOpenTab(MAIN_PANTRY_ROUTE)
                            else -> navController.navigate(route)
                        }
                    },
                ),
                areaMeals = { viewModel.getMealsByLocation(it) },
                timeMeals = { viewModel.getMealsByTimeOfDay(it) },
            )
            is HomeState.Error -> NoDataScreen(
                message = state.message.asString(),
                icon = Icons.Rounded.SearchOff,
                onRetry = { viewModel.getData() }
            )
        }
    }
}

private class HomeActions(
    val openMeal: (String?) -> Unit,
    val toggleSave: (MealResponse) -> Unit,
    val cook: (String) -> Unit,
    val openMeals: () -> Unit,
    val openCommunity: () -> Unit,
    val open: (String) -> Unit,
)

@Composable
private fun HomeContent(
    modifier: Modifier,
    meals: List<MealResponse>,
    dashboard: HomeDashboard,
    area: String?,
    savedIds: Set<String>,
    actions: HomeActions,
    areaMeals: (List<MealResponse>) -> List<MealResponse>,
    timeMeals: (List<MealResponse>) -> Pair<UiText, List<MealResponse>>,
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val (timeTitle, allIdeas) = remember(meals) { timeMeals(meals) }
    val allLocal = remember(meals, area) { if (area == null) emptyList() else areaMeals(meals) }
    val allSaved = remember(meals, savedIds) { meals.filter { it.idResponse in savedIds } }
    val community = remember(meals) { HomeDashboard.community(meals) }
    // Each recipe appears once on Home, in the most useful row it belongs to. Only the community row is always
    // complete, and what is in it can still be among the user's own (saved, cooked before).
    val (cookAgain, saved, ideas, local) = remember(dashboard, allSaved, allIdeas, allLocal, community) {
        HomeDashboard.distinctRows(
            listOf(dashboard.cookAgain, allSaved, allIdeas - community.toSet(), allLocal - community.toSet()),
            alreadyShown = dashboard.pantryPicks.map { it.match.meal.idResponse }.toSet()
        )
    }
    val pad = Modifier.padding(horizontal = 16.dp)
    // Row titles are resolved here: mealRow() runs outside composition.
    val timeTitleText = timeTitle.asString()
    val communityTitle = stringResource(R.string.community_home_row)
    val cookAgainTitle = stringResource(R.string.shell_cook_again)
    val savedTitle = stringResource(R.string.shell_saved_for_later)
    val areaTitle = area?.let { stringResource(R.string.shell_taste_of, it) }
    val seeAll = stringResource(R.string.shell_see_all)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "search") {
            Column(pad) {
                SearchPill(onClick = actions.openMeals)
                if (dashboard.dietProfile.isActive) {
                    DietNote(dashboard.dietProfile) { actions.open(Screen.DietProfileScreen.route) }
                }
            }
        }

        item(key = "today") {
            Column(pad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TodayCard(
                    next = HomeDashboard.nextPlanned(dashboard.todayPlan, hour),
                    plannedCount = dashboard.todayPlan.size,
                    hour = hour,
                    onOpen = { actions.openMeal(it.mealId) },
                    onCook = { actions.cook(it.mealId) },
                    onPlan = { actions.open(Screen.MealPlannerScreen.route) },
                )
                ScanTiles(onScan = { source -> actions.open("$FOOD_SCAN_ROUTE?source=$source") })
            }
        }

        item(key = "status") {
            Column(pad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NutritionTodayCard(onClick = { actions.open(Screen.NutritionScreen.route) })
                KitchenStatusCard(
                    dashboard = dashboard,
                    onPantry = { actions.open(Screen.BasketScreen.route) },
                    onJournal = { actions.open(Screen.CookJournalScreen.route) },
                )
            }
        }

        if (dashboard.pantryPicks.isNotEmpty()) {
            val usingUp = dashboard.pantryPicks.any { it.usesSoon.isNotEmpty() }
            item(key = "pantry") {
                Column(verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
                    SectionHeader(
                        icon = null,
                        title = stringResource(if (usingUp) R.string.shell_use_it_up else R.string.shell_cook_with_what_you_have),
                        subtitle = when {
                            !usingUp -> stringResource(R.string.shell_ready_or_close)
                            dashboard.useSoon.size >= 2 ->
                                stringResource(
                                    R.string.shell_before_spoils_two,
                                    LocalRecipeTexts.current.ingredient(dashboard.useSoon[0]),
                                    LocalRecipeTexts.current.ingredient(dashboard.useSoon[1])
                                )
                            else -> stringResource(R.string.shell_before_spoils_one, LocalRecipeTexts.current.ingredient(dashboard.useSoon.firstOrNull()))
                        },
                        modifier = pad
                    )
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(dashboard.pantryPicks, key = { "p_" + it.match.meal.idResponse }) { pick ->
                            val meal = pick.match.meal
                            RecipeCard(
                                title = meal.strMeal,
                                image = meal.strMealThumb,
                                meta = meal.strArea.cleanArea()?.let(LocalRecipeTexts.current::area),
                                badge = when {
                                    pick.usesSoon.isNotEmpty() -> CardBadge(
                                        stringResource(R.string.shell_badge_uses, LocalRecipeTexts.current.ingredient(pick.usesSoon.first()).lowercase()),
                                        Icons.Rounded.Timer,
                                        strong = true
                                    )
                                    pick.match.missing.isEmpty() -> CardBadge(stringResource(R.string.shell_badge_ready), Icons.Rounded.Check, strong = true)
                                    else -> CardBadge(
                                        stringResource(R.string.shell_badge_missing, pick.match.missing.size),
                                        Icons.Rounded.ShoppingCart
                                    )
                                },
                                isSaved = meal.idResponse in savedIds,
                                onToggleSave = { actions.toggleSave(meal) },
                                onClick = { actions.openMeal(meal.idResponse) }
                            )
                        }
                    }
                }
            }
        }

        mealRow(
            key = "community",
            title = communityTitle,
            seeAll = seeAll,
            meals = community,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = actions.openCommunity,
            showAuthor = true,
        )

        mealRow(
            key = "again",
            title = cookAgainTitle,
            seeAll = seeAll,
            meals = cookAgain,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = { actions.open(Screen.CookJournalScreen.route) },
        )

        mealRow(
            key = "saved",
            title = savedTitle,
            seeAll = seeAll,
            meals = saved,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = { actions.open(Screen.SavedMealsScreen.route) },
        )

        mealRow(
            key = "time",
            title = timeTitleText,
            seeAll = seeAll,
            meals = ideas,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = actions.openMeals,
        )

        if (areaTitle != null) {
            mealRow(
                key = "area",
                title = areaTitle,
                seeAll = seeAll,
                meals = local,
                savedIds = savedIds,
                actions = actions,
                onSeeAll = actions.openMeals,
            )
        }
    }
}

private fun String?.cleanArea(): String? = this?.takeUnless { it.isBlank() || it.equals("Unknown", ignoreCase = true) }

private fun androidx.compose.foundation.lazy.LazyListScope.mealRow(
    key: String,
    title: String,
    seeAll: String,
    meals: List<MealResponse>,
    savedIds: Set<String>,
    actions: HomeActions,
    onSeeAll: () -> Unit,
    /** Who shared it, instead of the cuisine. */
    showAuthor: Boolean = false,
) {
    if (meals.isEmpty()) return
    item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
            SectionHeader(
                icon = null,
                title = title,
                actionLabel = seeAll,
                onAction = onSeeAll,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(meals, key = { "${key}_" + it.idResponse }) { meal ->
                    RecipeCard(
                        title = meal.strMeal,
                        image = meal.strMealThumb,
                        meta = if (showAuthor) stringResource(R.string.community_by, meal.credit?.author.orEmpty())
                        else meal.strArea.cleanArea()?.let(LocalRecipeTexts.current::area),
                        isSaved = meal.idResponse in savedIds,
                        onToggleSave = { actions.toggleSave(meal) },
                        onClick = { actions.openMeal(meal.idResponse) }
                    )
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- Header bits */

@Composable
private fun SearchPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .kitchenCard(CircleShape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.shell_search_recipes), onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.shell_search_recipes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun DietNote(profile: DietProfile, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Rounded.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(
            stringResource(R.string.shell_diet_note, profile.summaryText()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ---------------------------------------------------------------- Today */

@Composable
private fun TodayCard(
    next: PlannedMeal?,
    plannedCount: Int,
    hour: Int,
    onOpen: (PlannedMeal) -> Unit,
    onCook: (PlannedMeal) -> Unit,
    onPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    if (next == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .kitchenCard(shape)
                .clickable(role = Role.Button, onClick = onPlan)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(
                        when (HomeDashboard.slotForHour(hour)) {
                            MealSlot.BREAKFAST -> R.string.shell_whats_for_breakfast
                            MealSlot.LUNCH -> R.string.shell_whats_for_lunch
                            MealSlot.DINNER -> R.string.shell_whats_for_dinner
                        }
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    stringResource(R.string.shell_plan_week_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                FoodIcon(R.drawable.food_icon_calendar, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isShortWindow()) 160.dp else 210.dp)
            .clip(shape)
            .clickable(role = Role.Button) { onOpen(next) }
    ) {
        RecipePhoto(
            url = next.image,
            title = next.name,
            contentDescription = LocalRecipeTexts.current.meal(next.name),
            large = true,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primaryContainer)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.2f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f)))
        )
        val slotName = stringResource(
            when (MealSlot.fromName(next.slot)) {
                MealSlot.BREAKFAST -> R.string.shell_slot_breakfast
                MealSlot.LUNCH -> R.string.shell_slot_lunch
                MealSlot.DINNER -> R.string.shell_slot_dinner
            }
        )
        val todayLabel = stringResource(R.string.shell_today_slot, slotName.uppercase())
        val moreLabel = if (plannedCount > 1) stringResource(R.string.shell_more_planned, plannedCount - 1) else null
        Text(
            text = if (moreLabel != null) "$todayLabel  $moreLabel" else todayLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .padding(16.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                LocalRecipeTexts.current.meal(next.name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Button(onClick = { onCook(next) }, shape = CircleShape) {
                FoodIcon(R.drawable.food_icon_pot, size = 20.dp, tint = LocalContentColor.current)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shell_cook), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* ---------------------------------------------------------------- Scan, status */

@Composable
internal fun ScanTiles(onScan: (source: String) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionTile(R.drawable.food_icon_scan_meal, stringResource(R.string.nutrition_scan)) { onScan("MEAL") }
        ActionTile(R.drawable.food_icon_scan_fridge, stringResource(R.string.shell_scan_fridge)) { onScan("FRIDGE") }
        ActionTile(R.drawable.food_icon_scan_receipt, stringResource(R.string.shell_scan_receipt)) { onScan("RECEIPT") }
    }
}

/** The pantry, with what to use first, and the cooking streak. */
@Composable
internal fun KitchenStatusCard(dashboard: HomeDashboard, onPantry: () -> Unit, onJournal: () -> Unit) {
    val stats = dashboard.stats
    val useSoon = dashboard.useSoon
    KitchenCard {
        CardRow(
            icon = R.drawable.food_icon_fridge,
            title = stringResource(R.string.shell_pantry_title),
            subtitle = if (dashboard.pantryCount == 0) stringResource(R.string.shell_add_items) else {
                stringResource(R.string.shell_pantry_at_home, dashboard.pantryCount) + " · " + when {
                    useSoon.size > 1 -> stringResource(R.string.shell_use_item_more, LocalRecipeTexts.current.ingredient(useSoon.first()), useSoon.size - 1)
                    useSoon.isNotEmpty() -> stringResource(R.string.shell_use_item, LocalRecipeTexts.current.ingredient(useSoon.first()))
                    else -> stringResource(R.string.shell_all_fresh)
                }
            },
            // Food about to go off is the one thing here that can't wait
            subtitleColor = if (useSoon.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onPantry
        )
        CardDivider(Modifier.padding(start = 56.dp))
        CardRow(
            icon = R.drawable.food_icon_flame,
            title = stringResource(R.string.shell_cooking_journal),
            subtitle = if (stats.currentStreak > 0) {
                pluralStringResource(R.plurals.shell_streak_days, stats.currentStreak, stats.currentStreak) + " · " +
                    stringResource(if (stats.cookedToday) R.string.shell_keep_it_up else R.string.shell_cook_today)
            } else stringResource(R.string.shell_no_streak) + " · " + stringResource(R.string.shell_cook_to_start),
            onClick = onJournal
        )
    }
}
