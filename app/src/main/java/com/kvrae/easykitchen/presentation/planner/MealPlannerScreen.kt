package com.kvrae.easykitchen.presentation.planner

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import android.text.format.DateFormat
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.Role
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import kotlin.math.roundToInt
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePhoto
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeListSkeleton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.domain.model.ShoppingListItem
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class SlotTarget(val date: LocalDate, val slot: MealSlot)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlannerScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    /** Shown as the Plan tab: no back button. */
    asTab: Boolean = false,
) {
    val viewModel = koinViewModel<MealPlannerViewModel>()
    val week by viewModel.week.collectAsState()
    val weekStart by viewModel.weekStart.collectAsState()
    val eaten by viewModel.eaten.collectAsState()
    val targetCalories by viewModel.targetCalories.collectAsState()
    val plannedCount by viewModel.plannedCount.collectAsState()
    val shoppingList by viewModel.shoppingList.collectAsState()
    val pickerState by viewModel.pickerState.collectAsState()

    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val planList = rememberLazyListState()
    var shownWeek by rememberSaveable { mutableStateOf<String?>(null) }
    // Each week opens at today, or at its first day. Only once, to keep the place when coming back.
    LaunchedEffect(week) {
        val start = week.firstOrNull()?.date?.toString() ?: return@LaunchedEffect
        if (shownWeek == start) return@LaunchedEffect
        shownWeek = start
        planList.scrollToItem(week.indexOfFirst { it.date == viewModel.today }.coerceAtLeast(0))
    }
    var pickerTarget by remember { mutableStateOf<SlotTarget?>(null) }
    val snackbar = LocalAppSnackbar.current
    val texts = LocalRecipeTexts.current
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context)) }
    }

    Scaffold(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (asTab) androidx.compose.foundation.layout.WindowInsets(0)
        else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.kitchen_plan_title),
                subtitle = pluralStringResource(R.plurals.kitchen_plan_planned_count, plannedCount, plannedCount),
                onBack = if (asTab) null else ({ navController.popBackStack() }),
            ) {
                if (selectedTab == 0 && plannedCount > 0) {
                    HeaderAction(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.kitchen_plan_clear_week), onClick = {
                        val removed = viewModel.clearWeek()
                        snackbar.show(context.getString(R.string.kitchen_plan_week_cleared), context.getString(R.string.recipes_undo)) {
                            viewModel.undoClearWeek(removed)
                        }
                    })
                }
                if (selectedTab == 1 && shoppingList.isNotEmpty()) {
                    // Less-used list actions go in a menu so the title keeps its room.
                    Box {
                        var menu by remember { mutableStateOf(false) }
                        HeaderAction(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.kitchen_shopping_actions), onClick = { menu = true })
                        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.kitchen_shopping_scan_receipt)) },
                                leadingIcon = { FoodIcon(R.drawable.food_icon_scan_receipt) },
                                onClick = {
                                    menu = false
                                    navController.navigate("${com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE}?source=RECEIPT")
                                }
                            )
                            if (shoppingList.any { it.isChecked }) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(R.string.kitchen_shopping_move_to_pantry)) },
                                    leadingIcon = { FoodIcon(R.drawable.food_icon_fridge) },
                                    onClick = {
                                        menu = false
                                        viewModel.moveCheckedToPantry()
                                    }
                                )
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(R.string.kitchen_shopping_uncheck_all)) },
                                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                                    onClick = {
                                        menu = false
                                        viewModel.clearChecks()
                                    }
                                )
                            }
                        }
                    }
                    val shareLabel = stringResource(R.string.kitchen_shopping_share)
                    HeaderAction(Icons.Rounded.Share, contentDescription = shareLabel, onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shoppingList.toShareText(weekStart, context, texts))
                        }
                        context.startActivity(Intent.createChooser(send, shareLabel))
                    })
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            val weekAndTabs: @Composable (Modifier, Modifier) -> Unit = { weekModifier, tabsModifier ->
                WeekSelector(
                    modifier = weekModifier,
                    weekStart = weekStart,
                    isCurrentWeek = !viewModel.today.isBefore(weekStart) && !viewModel.today.isAfter(weekStart.plusDays(6)),
                    onPrevious = viewModel::previousWeek,
                    onNext = viewModel::nextWeek,
                    onToday = viewModel::currentWeek,
                )
                PrimaryTabRow(modifier = tabsModifier, selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(stringResource(R.string.kitchen_plan_tab_plan)) })
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            val remaining = shoppingList.count { !it.isChecked && !it.inPantry }
                            Text(
                                if (remaining > 0) stringResource(R.string.kitchen_plan_tab_shopping_count, remaining)
                                else stringResource(R.string.kitchen_plan_tab_shopping)
                            )
                        }
                    )
                }
            }
            // One line instead of two when the screen is short.
            if (isShortWindow()) {
                Row(verticalAlignment = Alignment.CenterVertically) { weekAndTabs(Modifier.weight(1f), Modifier.weight(1f)) }
            } else {
                weekAndTabs(Modifier, Modifier)
            }
            if (selectedTab == 0) {
                WeekPlan(
                    listState = planList,
                    week = week,
                    today = viewModel.today,
                    eaten = eaten,
                    targetCalories = targetCalories,
                    onAdd = { date, slot ->
                        pickerTarget = SlotTarget(date, slot)
                        viewModel.loadRecipes()
                    },
                    onOpen = { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/${it.mealId}") },
                    onRemove = { viewModel.removeMeal(it.id) },
                    onEaten = viewModel::markEaten,
                    onRemoveEaten = { food ->
                        val name = if (food.mealId != null) texts.meal(food.name) else food.name
                        viewModel.removeEaten(food)
                        snackbar.show(context.getString(R.string.recipes_removed, name), context.getString(R.string.recipes_undo)) {
                            viewModel.undoRemoveEaten(food)
                        }
                    },
                )
            } else {
                ShoppingList(items = shoppingList, onToggle = viewModel::toggleItem, onRemove = viewModel::removeExtra)
            }
        }
    }

    pickerTarget?.let { target ->
        RecipePickerSheet(
            title = "${target.date.dayOfWeek.displayName()} · ${stringResource(target.slot.labelRes)}",
            state = pickerState,
            onRetry = viewModel::loadRecipes,
            onDismiss = { pickerTarget = null },
            onPick = { meal ->
                viewModel.addMeal(target.date, target.slot, meal)
                pickerTarget = null
            }
        )
    }
}

@Composable
private fun WeekSelector(
    weekStart: LocalDate,
    isCurrentWeek: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = Locale.getDefault().let { remember(it) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "MMMd"), it) } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) { Icon(Icons.Rounded.ChevronLeft, contentDescription = stringResource(R.string.kitchen_plan_previous_week)) }
        Text(
            text = stringResource(
                R.string.kitchen_plan_week_range,
                weekStart.format(formatter),
                weekStart.plusDays(6).format(formatter)
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (!isCurrentWeek) {
            TextButton(onClick = onToday) { Text(stringResource(R.string.kitchen_plan_this_week)) }
        }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(R.string.kitchen_plan_next_week)) }
    }
}

@Composable
private fun WeekPlan(
    listState: LazyListState,
    week: List<DayPlan>,
    today: LocalDate,
    eaten: Map<LocalDate, List<FoodLog>>,
    targetCalories: Int?,
    onAdd: (LocalDate, MealSlot) -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
    onEaten: (PlannedMeal) -> Unit,
    onRemoveEaten: (FoodLog) -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(week, key = { it.date.toString() }) { day ->
            DayCard(
                day = day,
                today = today,
                eaten = eaten[day.date].orEmpty(),
                targetCalories = targetCalories,
                onAdd = onAdd,
                onOpen = onOpen,
                onRemove = onRemove,
                onEaten = onEaten,
                onRemoveEaten = onRemoveEaten,
            )
        }
    }
}

@Composable
private fun DayCard(
    day: DayPlan,
    today: LocalDate,
    eaten: List<FoodLog>,
    targetCalories: Int?,
    onAdd: (LocalDate, MealSlot) -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
    onEaten: (PlannedMeal) -> Unit,
    onRemoveEaten: (FoodLog) -> Unit,
) {
    val isToday = day.date == today
    KitchenCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isToday) stringResource(R.string.kitchen_today) else "${day.date.dayOfMonth} ${
                        day.date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    }",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (eaten.isNotEmpty()) {
                    val calories = eaten.sumOf { it.calories }.roundToInt()
                    Text(
                        text = if (targetCalories == null) stringResource(R.string.kitchen_meal_calories, calories)
                        else stringResource(R.string.nutrition_calories_of, calories, targetCalories),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                }
            }
            MealSlot.entries.forEach { slot ->
                val meals = day.slots[slot].orEmpty()
                SlotRow(
                    label = stringResource(slot.labelRes),
                    meals = meals,
                    eaten = eaten.filter { it.time == slot.name },
                    canBeEaten = !day.date.isAfter(today),
                    onAdd = { onAdd(day.date, slot) },
                    onOpen = onOpen,
                    onRemove = onRemove,
                    onEaten = onEaten,
                    onRemoveEaten = onRemoveEaten,
                )
            }
            val snacks = eaten.filter { EatingTime.fromName(it.time) == EatingTime.SNACK }
            if (snacks.isNotEmpty()) SlotRow(
                label = stringResource(EatingTime.SNACK.labelRes),
                meals = emptyList(),
                eaten = snacks,
                canBeEaten = false,
                onAdd = null,
                onOpen = onOpen,
                onRemove = onRemove,
                onEaten = onEaten,
                onRemoveEaten = onRemoveEaten,
            )
        }
    }
}

/** The planned meals, then what was eaten without being planned. */
@Composable
private fun SlotRow(
    label: String,
    meals: List<PlannedMeal>,
    eaten: List<FoodLog>,
    canBeEaten: Boolean,
    /** Null for snacks, which aren't planned. */
    onAdd: (() -> Unit)?,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
    onEaten: (PlannedMeal) -> Unit,
    onRemoveEaten: (FoodLog) -> Unit,
) {
    // A meal eaten twice shows once as planned and once below
    val plannedEaten = meals.associate { meal -> meal.id to eaten.firstOrNull { it.isServingOf(meal) } }
    val shownWithPlan = plannedEaten.values.mapNotNull { it?.id }.toSet()
    // The label is above the meals, not beside them, so long names and large text have the full width
    Column {
        // The button goes below the label when both don't fit
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            if (onAdd != null) Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onAdd)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(if (meals.isEmpty()) R.string.kitchen_plan_add_meal else R.string.kitchen_plan_add_another),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        meals.forEach { meal ->
            val food = plannedEaten[meal.id]
            PlannedMealChip(
                meal = meal,
                eaten = food,
                onClick = { onOpen(meal) },
                onRemove = { onRemove(meal) },
                onToggleEaten = if (!canBeEaten) null else ({ if (food == null) onEaten(meal) else onRemoveEaten(food) }),
            )
        }
        eaten.filter { it.id !in shownWithPlan }.forEach { food -> EatenChip(food, onRemove = { onRemoveEaten(food) }) }
    }
}

@Composable
private fun PlannedMealChip(
    meal: PlannedMeal,
    eaten: FoodLog?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    /** Null for days that haven't come yet. */
    onToggleEaten: (() -> Unit)?,
) {
    val name = LocalRecipeTexts.current.meal(meal.name)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecipePhoto(
            url = meal.image,
            title = meal.name,
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (eaten != null) EatenLabel(eaten)
        }
        if (onToggleEaten != null) IconButton(onClick = onToggleEaten, modifier = Modifier.size(32.dp)) {
            Icon(
                if (eaten != null) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                contentDescription = stringResource(if (eaten != null) R.string.nutrition_not_eaten else R.string.nutrition_i_ate_this, name),
                modifier = Modifier.size(22.dp),
                tint = if (eaten != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RemoveButton(name, onRemove)
    }
}

/** Food that was eaten without being planned. */
@Composable
private fun EatenChip(food: FoodLog, onRemove: () -> Unit) {
    val name = if (food.mealId != null) LocalRecipeTexts.current.meal(food.name) else food.name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 9.dp).size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            EatenLabel(food)
        }
        RemoveButton(name, onRemove)
    }
}

@Composable
private fun EatenLabel(food: FoodLog) {
    Text(
        stringResource(R.string.nutrition_eaten, food.calories.roundToInt()),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RemoveButton(name: String, onRemove: () -> Unit) {
    IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
        Icon(
            Icons.Rounded.Close,
            contentDescription = stringResource(R.string.kitchen_remove_item, name),
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ShoppingList(
    items: List<ShoppingListItem>,
    onToggle: (ShoppingListItem) -> Unit,
    onRemove: (ShoppingListItem) -> Unit,
) {
    if (items.isEmpty()) {
        EmptyMessage(
            title = stringResource(R.string.kitchen_shopping_empty_title),
            body = stringResource(R.string.kitchen_shopping_empty_body)
        )
        return
    }
    val texts = LocalRecipeTexts.current
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(items, key = { it.key }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(item) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = item.isChecked, onCheckedChange = { onToggle(item) })
                Column(Modifier.weight(1f)) {
                    Text(
                        text = texts.ingredient(item.name),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
                        color = if (item.isChecked || item.inPantry) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    val inPantryText = stringResource(R.string.kitchen_shopping_in_pantry)
                    val forMeals = item.mealNames.takeIf { it.isNotEmpty() }
                        ?.let { stringResource(R.string.kitchen_shopping_for_meals, it.joinToString(", ") { name -> texts.meal(name) }) }
                    val subtitle = listOfNotNull(
                        inPantryText.takeIf { item.inPantry },
                        forMeals
                    ).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.inPantry) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (item.measures.isNotEmpty()) {
                    Text(
                        text = item.measures.joinToString(" + ") { texts.measure(it) },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .width(110.dp)
                    )
                }
                if (item.isExtra) {
                    IconButton(onClick = { onRemove(item) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.kitchen_shopping_remove_item, texts.ingredient(item.name)),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipePickerSheet(
    title: String,
    state: RecipePickerState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (MealResponse) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val texts = LocalRecipeTexts.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize(0.9f)
                .padding(horizontal = 16.dp)
        ) {
            Text(stringResource(R.string.kitchen_plan_pick_recipe), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.kitchen_plan_search_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            when (state) {
                RecipePickerState.Idle, RecipePickerState.Loading -> RecipeListSkeleton()

                is RecipePickerState.Error -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(state.message.asString(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.kitchen_retry)) }
                }

                is RecipePickerState.Loaded -> {
                    val results = remember(state.meals, query, texts) {
                        val q = query.trim()
                        if (q.isEmpty()) state.meals
                        else state.meals.filter {
                            texts.matchesMeal(q, it.strMeal, it.strArea, it.strCategory)
                        }
                    }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(results, key = { it.idResponse.orEmpty() }) { meal ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPick(meal) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecipePhoto(
                                    url = meal.strMealThumb,
                                    title = meal.strMeal,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        texts.meal(meal.strMeal),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        listOfNotNull(meal.strArea?.let(texts::area), meal.strCategory?.let(texts::category)).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMessage(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
