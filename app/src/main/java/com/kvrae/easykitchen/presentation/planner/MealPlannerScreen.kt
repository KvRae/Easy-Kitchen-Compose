package com.kvrae.easykitchen.presentation.planner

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Kitchen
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.domain.model.ShoppingListItem
import com.kvrae.easykitchen.presentation.miscellaneous.components.CustomAlertDialogWithContent
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import com.kvrae.easykitchen.presentation.miscellaneous.kit.mealPlaceholder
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
    val plannedCount by viewModel.plannedCount.collectAsState()
    val shoppingList by viewModel.shoppingList.collectAsState()
    val pickerState by viewModel.pickerState.collectAsState()

    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var pickerTarget by remember { mutableStateOf<SlotTarget?>(null) }
    var confirmClearWeek by remember { mutableStateOf(false) }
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
                    HeaderAction(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.kitchen_plan_clear_week), onClick = { confirmClearWeek = true })
                }
                if (selectedTab == 1 && shoppingList.isNotEmpty()) {
                    // Less-used list actions go in a menu so the title keeps its room.
                    Box {
                        var menu by remember { mutableStateOf(false) }
                        HeaderAction(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.kitchen_shopping_actions), onClick = { menu = true })
                        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.kitchen_shopping_scan_receipt)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    navController.navigate("${com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE}?source=RECEIPT")
                                }
                            )
                            if (shoppingList.any { it.isChecked }) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(R.string.kitchen_shopping_move_to_pantry)) },
                                    leadingIcon = { Icon(Icons.Rounded.Kitchen, contentDescription = null) },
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
                    week = week,
                    today = viewModel.today,
                    onAdd = { date, slot ->
                        pickerTarget = SlotTarget(date, slot)
                        viewModel.loadRecipes()
                    },
                    onOpen = { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/${it.mealId}") },
                    onRemove = { viewModel.removeMeal(it.id) },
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

    if (confirmClearWeek) {
        CustomAlertDialogWithContent(
            onDismiss = { confirmClearWeek = false },
            title = stringResource(R.string.kitchen_plan_clear_week_title),
            confirmText = stringResource(R.string.kitchen_clear),
            dismissText = stringResource(R.string.kitchen_cancel),
            onConfirm = {
                viewModel.clearWeek()
                confirmClearWeek = false
            },
            content = { Text(stringResource(R.string.kitchen_plan_clear_week_body)) }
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
    val formatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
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
    week: List<DayPlan>,
    today: LocalDate,
    onAdd: (LocalDate, MealSlot) -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(week, key = { it.date.toString() }) { day ->
            DayCard(day = day, isToday = day.date == today, onAdd = onAdd, onOpen = onOpen, onRemove = onRemove)
        }
    }
}

@Composable
private fun DayCard(
    day: DayPlan,
    isToday: Boolean,
    onAdd: (LocalDate, MealSlot) -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
            MealSlot.entries.forEach { slot ->
                SlotRow(
                    slot = slot,
                    meals = day.slots[slot].orEmpty(),
                    onAdd = { onAdd(day.date, slot) },
                    onOpen = onOpen,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun SlotRow(
    slot: MealSlot,
    meals: List<PlannedMeal>,
    onAdd: () -> Unit,
    onOpen: (PlannedMeal) -> Unit,
    onRemove: (PlannedMeal) -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = stringResource(slot.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(84.dp)
                .padding(top = 10.dp)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            meals.forEach { meal ->
                PlannedMealChip(meal = meal, onClick = { onOpen(meal) }, onRemove = { onRemove(meal) })
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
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
    }
}

@Composable
private fun PlannedMealChip(meal: PlannedMeal, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = meal.image,
            placeholder = mealPlaceholder(meal.name),
            error = mealPlaceholder(meal.name),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = LocalRecipeTexts.current.meal(meal.name),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.kitchen_remove_item, LocalRecipeTexts.current.meal(meal.name)),
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
                RecipePickerState.Idle, RecipePickerState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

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
                                AsyncImage(
                                    model = meal.strMealThumb,
                                    placeholder = mealPlaceholder(meal.strMeal),
                                    error = mealPlaceholder(meal.strMeal),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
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
