package com.kvrae.easykitchen.presentation.home

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.presentation.diet.summaryText
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardBadge
import com.kvrae.easykitchen.presentation.miscellaneous.kit.IconBadge
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.SectionHeader
import com.kvrae.easykitchen.presentation.miscellaneous.screens.CircularLoadingScreen
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.COOK_MODE_ROUTE
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import com.kvrae.easykitchen.utils.MAIN_MEALS_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PANTRY_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PLAN_ROUTE
import com.kvrae.easykitchen.utils.Screen
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.presentation.miscellaneous.kit.mealPlaceholder
import org.koin.androidx.compose.koinViewModel
import java.util.Calendar

/** Below this many pantry items, Home invites the user to scan their fridge or a receipt. */
private const val SMALL_PANTRY = 5

/** Space between a section title and its recipes: tighter than between sections, so they read as one. */
private val SECTION_GAP = 12.dp

/** The one background for quiet cards on Home; accents are kept for what needs attention. */
private val cardColor: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

/**
 * Home is ordered by what the user can act on right now: today's plan, what to cook from the
 * pantry (expiring items first), recipes they liked, saved ones, then ideas. Browsing and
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
            is HomeState.Loading -> CircularLoadingScreen(lottieRawRes = R.raw.food_loading, size = 360.dp)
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
    // Each recipe appears once on Home, in the most useful row it belongs to.
    val (cookAgain, saved, ideas, local) = remember(dashboard, allSaved, allIdeas, allLocal) {
        HomeDashboard.distinctRows(
            listOf(dashboard.cookAgain, allSaved, allIdeas, allLocal),
            alreadyShown = dashboard.pantryPicks.map { it.match.meal.idResponse }.toSet()
        )
    }
    val pad = Modifier.padding(horizontal = 16.dp)
    // Row titles are resolved here: mealRow() runs outside composition.
    val timeTitleText = timeTitle.asString()
    val cookAgainTitle = stringResource(R.string.shell_cook_again)
    val cookAgainSubtitle = stringResource(R.string.shell_recipes_you_loved)
    val savedTitle = stringResource(R.string.shell_saved_for_later)
    val savedSubtitle = stringResource(R.string.shell_drawer_saved_sub)
    val timeSubtitle = stringResource(R.string.shell_picked_for_time)
    val areaTitle = area?.let { stringResource(R.string.shell_taste_of, it) }
    val areaSubtitle = stringResource(R.string.shell_dishes_around_you)
    val seeAll = stringResource(R.string.shell_see_all)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "search") {
            Column(pad, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchPill(onClick = actions.openMeals)
                if (dashboard.dietProfile.isActive) {
                    DietNote(dashboard.dietProfile) { actions.open(Screen.DietProfileScreen.route) }
                }
            }
        }

        item(key = "today") {
            TodayCard(
                next = HomeDashboard.nextPlanned(dashboard.todayPlan, hour),
                plannedCount = dashboard.todayPlan.size,
                hour = hour,
                onOpen = { actions.openMeal(it.mealId) },
                onCook = { actions.cook(it.mealId) },
                onPlan = { actions.open(Screen.MealPlannerScreen.route) },
                modifier = pad
            )
        }

        item(key = "status") {
            Row(pad, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val stats = dashboard.stats
                StatusCard(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = if (stats.currentStreak > 0) {
                        pluralStringResource(R.plurals.shell_streak_days, stats.currentStreak, stats.currentStreak)
                    } else {
                        stringResource(R.string.shell_no_streak)
                    },
                    subtitle = when {
                        stats.currentStreak > 0 && !stats.cookedToday -> stringResource(R.string.shell_cook_today)
                        stats.currentStreak > 0 -> stringResource(R.string.shell_keep_it_up)
                        else -> stringResource(R.string.shell_cook_to_start)
                    },
                    onClick = { actions.open(Screen.CookJournalScreen.route) }
                )
                StatusCard(
                    icon = Icons.Rounded.Kitchen,
                    title = stringResource(R.string.shell_pantry_at_home, dashboard.pantryCount),
                    subtitle = when {
                        dashboard.useSoon.size > 1 ->
                            stringResource(R.string.shell_use_item_more, dashboard.useSoon.first(), dashboard.useSoon.size - 1)
                        dashboard.useSoon.isNotEmpty() -> stringResource(R.string.shell_use_item, dashboard.useSoon.first())
                        dashboard.pantryCount == 0 -> stringResource(R.string.shell_add_items)
                        else -> stringResource(R.string.shell_all_fresh)
                    },
                    highlight = dashboard.useSoon.isNotEmpty(),
                    onClick = { actions.open(Screen.BasketScreen.route) }
                )
            }
        }

        if (dashboard.pantryPicks.isNotEmpty()) {
            val usingUp = dashboard.pantryPicks.any { it.usesSoon.isNotEmpty() }
            item(key = "pantry") {
                Column(verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
                    SectionHeader(
                        icon = if (usingUp) Icons.Rounded.Eco else Icons.Rounded.Kitchen,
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

        item(key = "meal_scan") {
            MealScanCard(onClick = { actions.open("$FOOD_SCAN_ROUTE?source=MEAL") }, modifier = pad)
        }

        if (dashboard.pantryCount < SMALL_PANTRY) {
            item(key = "scan") {
                ScanCard(
                    empty = dashboard.pantryCount == 0,
                    onFridge = { actions.open(FOOD_SCAN_ROUTE) },
                    onReceipt = { actions.open("$FOOD_SCAN_ROUTE?source=RECEIPT") },
                    modifier = pad
                )
            }
        }

        mealRow(
            key = "again",
            icon = Icons.Rounded.History,
            title = cookAgainTitle,
            subtitle = cookAgainSubtitle,
            seeAll = seeAll,
            meals = cookAgain,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = { actions.open(Screen.CookJournalScreen.route) },
        )

        mealRow(
            key = "saved",
            icon = Icons.Rounded.Favorite,
            title = savedTitle,
            subtitle = savedSubtitle,
            seeAll = seeAll,
            meals = saved,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = { actions.open(Screen.SavedMealsScreen.route) },
        )

        mealRow(
            key = "time",
            icon = timeIcon(hour),
            title = timeTitleText,
            subtitle = timeSubtitle,
            seeAll = seeAll,
            meals = ideas,
            savedIds = savedIds,
            actions = actions,
            onSeeAll = actions.openMeals,
        )

        if (areaTitle != null) {
            mealRow(
                key = "area",
                icon = Icons.Rounded.Public,
                title = areaTitle,
                subtitle = areaSubtitle,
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

private fun timeIcon(hour: Int): ImageVector = when (hour) {
    in 5..10 -> Icons.Rounded.WbSunny
    in 11..15 -> Icons.Rounded.LunchDining
    in 16..20 -> Icons.Rounded.DinnerDining
    else -> Icons.Rounded.Bedtime
}

private fun androidx.compose.foundation.lazy.LazyListScope.mealRow(
    key: String,
    icon: ImageVector,
    title: String,
    subtitle: String?,
    seeAll: String,
    meals: List<MealResponse>,
    savedIds: Set<String>,
    actions: HomeActions,
    onSeeAll: () -> Unit,
) {
    if (meals.isEmpty()) return
    item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
            SectionHeader(
                icon = icon,
                title = title,
                subtitle = subtitle,
                actionLabel = seeAll,
                onAction = onSeeAll,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(meals, key = { "${key}_" + it.idResponse }) { meal ->
                    RecipeCard(
                        title = meal.strMeal,
                        image = meal.strMealThumb,
                        meta = meal.strArea.cleanArea()?.let(LocalRecipeTexts.current::area),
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
            .height(56.dp)
            .clip(CircleShape)
            .background(cardColor)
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
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Rounded.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
        Text(
            stringResource(R.string.shell_diet_note, profile.summaryText()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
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
    val shape = MaterialTheme.shapes.large
    if (next == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                // Same flat accent tint as the login panel
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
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
                Icon(
                    painterResource(R.drawable.ic_meal_calendar),
                    contentDescription = stringResource(R.string.shell_plan_meals),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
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
        AsyncImage(
            model = next.image,
            placeholder = mealPlaceholder(next.name),
            error = mealPlaceholder(next.name),
            contentDescription = LocalRecipeTexts.current.meal(next.name),
            contentScale = ContentScale.Crop,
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
                Icon(painterResource(R.drawable.cook_filled), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shell_cook), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* ---------------------------------------------------------------- Status, scan */

/** Icon on top, so both lines get the card's full width and aren't cut off in longer languages. */
@Composable
private fun RowScope.StatusCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.large)
            .background(if (highlight) colors.tertiaryContainer else cardColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        IconBadge(icon)
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlight) colors.onTertiaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (highlight) colors.onTertiaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MealScanCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cardColor)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBadge(Icons.Rounded.Restaurant)
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.kitchen_meal_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.kitchen_meal_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScanCard(empty: Boolean, onFridge: () -> Unit, onReceipt: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cardColor)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(Icons.Rounded.PhotoCamera)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (empty) R.string.shell_fill_pantry_fast else R.string.shell_add_more_pantry),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.shell_scan_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = onFridge, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shell_fridge))
            }
            FilledTonalButton(onClick = onReceipt, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.shell_receipt))
            }
        }
    }
}
