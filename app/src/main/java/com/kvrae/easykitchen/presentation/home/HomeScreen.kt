package com.kvrae.easykitchen.presentation.home

import SearchBarField
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.presentation.miscellaneous.screens.CircularLoadingScreen
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.utils.COOK_MODE_ROUTE
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import com.kvrae.easykitchen.utils.Screen
import org.koin.androidx.compose.koinViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
) {
    val viewModel = koinViewModel<HomeViewModel>()
    val homeState by viewModel.homeState.collectAsState()
    val dashboard by viewModel.dashboard.collectAsState()

    PullToRefreshBox(
        modifier = Modifier.statusBarsPadding(),
        isRefreshing = false,
        state = rememberPullToRefreshState(),
        onRefresh = { viewModel.getData(forceRefresh = true) }
    ) {
        when (val state = homeState) {
            is HomeState.Loading -> CircularLoadingScreen(lottieRawRes = R.raw.food_loading, size = 360.dp)
            is HomeState.Success -> HomeContent(
                modifier = modifier,
                navController = navController,
                meals = state.meals,
                categories = state.categories,
                dashboard = dashboard,
                viewModel = viewModel
            )
            is HomeState.Error -> NoDataScreen(
                message = state.message,
                icon = Icons.Rounded.SearchOff,
                onRetry = { viewModel.getData(forceRefresh = true) }
            )
        }
    }
}

@Composable
private fun HomeContent(
    modifier: Modifier,
    navController: NavController,
    meals: List<MealResponse>,
    categories: List<CategoryResponse>,
    dashboard: HomeDashboard,
    viewModel: HomeViewModel,
) {
    val openMeal: (String?) -> Unit = { id ->
        if (!id.isNullOrBlank()) {
            viewModel.onMealViewed(id)
            navController.navigate("${Screen.MealDetailsScreen.route}/$id")
        }
    }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val (timeTitle, timeMeals) = remember(meals) { viewModel.getMealsByTimeOfDay(meals) }
    val (locationTitle, locationMeals) = remember(meals) { viewModel.getLocationSection(meals) }
    val featured = viewModel.getFeaturedMeal(meals)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "search") {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchBarField(
                    modifier = Modifier.padding(top = 8.dp),
                    navController = navController,
                    placeholder = stringResource(id = R.string.search_meal),
                )
                if (dashboard.dietProfile.isActive) {
                    DietNote(dashboard.dietProfile) { navController.navigate(Screen.DietProfileScreen.route) }
                }
            }
        }

        item(key = "today") {
            TodayCard(
                next = HomeDashboard.nextPlanned(dashboard.todayPlan, hour),
                plannedCount = dashboard.todayPlan.size,
                hour = hour,
                onOpen = { openMeal(it.mealId) },
                onCook = { navController.navigate("$COOK_MODE_ROUTE/${it.mealId}") },
                onPlan = { navController.navigate(Screen.MealPlannerScreen.route) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item(key = "status") {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val stats = dashboard.stats
                StatusChip(
                    emoji = "🔥",
                    title = when {
                        stats.currentStreak > 0 -> "${stats.currentStreak}-day streak"
                        else -> "No streak yet"
                    },
                    subtitle = when {
                        stats.currentStreak > 0 && !stats.cookedToday -> "Cook today to keep it"
                        stats.currentStreak > 0 -> "Nice cooking!"
                        else -> "Cook today to start"
                    },
                    onClick = { navController.navigate(Screen.CookJournalScreen.route) }
                )
                StatusChip(
                    emoji = "🧺",
                    title = if (dashboard.pantryCount == 1) "1 item at home" else "${dashboard.pantryCount} items at home",
                    subtitle = when {
                        dashboard.useSoon.isNotEmpty() -> "Use soon: ${dashboard.useSoon.first()}" +
                            if (dashboard.useSoon.size > 1) " +${dashboard.useSoon.size - 1}" else ""
                        dashboard.pantryCount == 0 -> "Add what you have"
                        else -> "Nothing expiring"
                    },
                    highlight = dashboard.useSoon.isNotEmpty(),
                    onClick = { navController.navigate(Screen.BasketScreen.route) }
                )
            }
        }

        item(key = "actions") {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction(Icons.Rounded.PhotoCamera, "Scan fridge") { navController.navigate(FOOD_SCAN_ROUTE) }
                QuickAction(Icons.AutoMirrored.Rounded.ReceiptLong, "Receipt") { navController.navigate("$FOOD_SCAN_ROUTE?source=RECEIPT") }
                QuickAction(Icons.Rounded.Kitchen, "Pantry") { navController.navigate(Screen.BasketScreen.route) }
                QuickAction(Icons.Rounded.CalendarMonth, "Planner") { navController.navigate(Screen.MealPlannerScreen.route) }
            }
        }

        if (dashboard.pantryPicks.isNotEmpty()) {
            item(key = "pantry_header") {
                SectionHeader("🥕", "Cook with what you have", "From your pantry")
            }
            item(key = "pantry_row") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(dashboard.pantryPicks, key = { "p_" + it.meal.idResponse }) { match ->
                        PhotoMealCard(
                            name = match.meal.strMeal,
                            image = match.meal.strMealThumb,
                            subtitle = match.meal.strArea,
                            badge = if (match.missing.isEmpty()) "Ready to cook" else "Missing ${match.missing.size}",
                            badgeStrong = match.missing.isEmpty(),
                            onClick = { openMeal(match.meal.idResponse) }
                        )
                    }
                }
            }
        }

        if (featured != null) {
            item(key = "continue") {
                ContinueCard(featured, Modifier.padding(horizontal = 16.dp)) { openMeal(featured.idResponse) }
            }
        }

        if (categories.isNotEmpty()) {
            item(key = "categories_header") { SectionHeader("🍽️", "Categories") }
            item(key = "categories_row") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(categories, key = { "c_" + (it.idResponse ?: it.strCategory) }) { category ->
                        CategoryPill(category.strCategory.orEmpty(), category.strCategoryThumb) {
                            val name = category.strCategory ?: return@CategoryPill
                            navController.navigate("${Screen.FilteredMealsScreen.route}/category/${Uri.encode(name)}")
                        }
                    }
                }
            }
        }

        if (timeMeals.isNotEmpty()) {
            item(key = "time_header") { SectionHeader(timeEmoji(hour), timeTitle) }
            item(key = "time_row") {
                MealRow(timeMeals, keyPrefix = "t_", onClick = openMeal)
            }
        }

        if (locationMeals.isNotEmpty()) {
            item(key = "location_header") { SectionHeader("📍", locationTitle) }
            item(key = "location_row") {
                MealRow(locationMeals, keyPrefix = "l_", cardWidth = 220.dp, onClick = openMeal)
            }
        }
    }
}

private fun timeEmoji(hour: Int) = when (hour) {
    in 5..10 -> "🍳"
    in 11..15 -> "🥗"
    in 16..20 -> "🍲"
    else -> "🌙"
}

/* ---------------------------------------------------------------- Header bits */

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
        Text("🥗", style = MaterialTheme.typography.labelMedium)
        Text(
            "Recipes for you: ${profile.summary()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(emoji: String, title: String, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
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
    val shape = RoundedCornerShape(28.dp)
    if (next == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
                    )
                )
                .clickable(role = Role.Button, onClick = onPlan)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Nothing planned for ${HomeDashboard.slotForHour(hour).label.lowercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    "Plan your week and get a shopping list in one tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_meal_calendar),
                    contentDescription = "Plan meals",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .clickable(role = Role.Button) { onOpen(next) }
    ) {
        AsyncImage(
            model = next.image,
            contentDescription = next.name,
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
        Text(
            text = buildString {
                append("TODAY · ").append(MealSlot.fromName(next.slot).label.uppercase())
                if (plannedCount > 1) append("  +${plannedCount - 1} more")
            },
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
                next.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Button(onClick = { onCook(next) }, shape = CircleShape) {
                Icon(painterResource(R.drawable.cook_filled), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cook", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* ---------------------------------------------------------------- Status & actions */

@Composable
private fun RowScope.StatusChip(
    emoji: String,
    title: String,
    subtitle: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (highlight) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RowScope.QuickAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/* ---------------------------------------------------------------- Cards */

@Composable
private fun MealRow(meals: List<MealResponse>, keyPrefix: String, cardWidth: Dp = 170.dp, onClick: (String?) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(meals, key = { keyPrefix + it.idResponse }) { meal ->
            PhotoMealCard(
                name = meal.strMeal,
                image = meal.strMealThumb,
                subtitle = meal.strArea?.takeUnless { it.equals("Unknown", ignoreCase = true) },
                width = cardWidth,
                onClick = { onClick(meal.idResponse) }
            )
        }
    }
}

@Composable
private fun PhotoMealCard(
    name: String?,
    image: String?,
    subtitle: String?,
    width: Dp = 170.dp,
    badge: String? = null,
    badgeStrong: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(220.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        AsyncImage(
            model = image,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f)))
        )
        badge?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (badgeStrong) MaterialTheme.colorScheme.onPrimary else Color.White,
                modifier = Modifier
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(if (badgeStrong) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        ) {
            Text(
                name.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun ContinueCard(meal: MealResponse, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AsyncImage(
            model = meal.strMealThumb,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Column(Modifier.weight(1f)) {
            Text("Continue where you left off", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(meal.strMeal.orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 6.dp)
        )
    }
}

@Composable
private fun CategoryPill(name: String, image: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
        )
        Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
