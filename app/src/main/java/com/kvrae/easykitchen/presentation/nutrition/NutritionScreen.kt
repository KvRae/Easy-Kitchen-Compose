package com.kvrae.easykitchen.presentation.nutrition

import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCard
import com.kvrae.easykitchen.utils.Screen
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardBadge
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipeCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.SectionHeader
import com.kvrae.easykitchen.domain.model.MealSuggestions
import androidx.compose.foundation.lazy.LazyRow
import kotlin.math.abs
import com.kvrae.easykitchen.domain.model.BodyGoal
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.model.FoodTotal
import com.kvrae.easykitchen.domain.model.NutritionDay
import com.kvrae.easykitchen.domain.model.NutritionSummary
import com.kvrae.easykitchen.domain.model.NutritionTargets
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import com.kvrae.easykitchen.utils.NUTRITION_NEEDS_ROUTE
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** What the user ate in a day, week or month, next to what they need. */
@Composable
fun NutritionScreen(navController: NavController) {
    val viewModel = koinViewModel<NutritionViewModel>()
    val state by viewModel.state.collectAsState()
    val suggestionsViewModel = koinViewModel<MealSuggestionsViewModel>()
    val suggestions by suggestionsViewModel.suggestions.collectAsState()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val texts = LocalRecipeTexts.current
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.onShown()
        suggestionsViewModel.onShown()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.nutrition_title),
                subtitle = stringResource(R.string.nutrition_subtitle),
                onBack = { navController.popBackStack() }
            ) {
                HeaderAction(Icons.Rounded.Tune, contentDescription = stringResource(R.string.nutrition_needs_title), onClick = { navController.navigate(NUTRITION_NEEDS_ROUTE) })
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "period") { PeriodPicker(state.range, viewModel) }
            if (state.isLoading) return@LazyColumn

            if (state.targets == null) item(key = "needs") { NeedsPrompt { navController.navigate(NUTRITION_NEEDS_ROUTE) } }

            if (state.range.period == NutritionPeriod.DAY) {
                item(key = "day") { TotalCard(state.summary.total, state.targets, isAverage = false) }
                item(key = "add") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { navController.navigate("$FOOD_SCAN_ROUTE?source=MEAL") }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.nutrition_scan), textAlign = TextAlign.Center)
                        }
                        FilledTonalButton(onClick = { adding = true }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.nutrition_add_food), textAlign = TextAlign.Center)
                        }
                    }
                }
                item(key = "water") { WaterCard(state.water, viewModel::addWater, viewModel::removeLastWater, showHint = true) }
                val ideas = suggestions
                if (state.range.date == state.range.today && state.targets != null && ideas != null && ideas.meals.isNotEmpty()) {
                    item(key = "ideas") { SuggestionsRow(ideas, state.goal) { id -> navController.navigate("${Screen.MealDetailsScreen.route}/$id") } }
                }
                if (state.foods.isEmpty()) item(key = "empty") { Hint(stringResource(R.string.nutrition_empty_day)) }
                else item(key = "edit_hint") { Hint(stringResource(R.string.nutrition_edit_hint)) }
                EatingTime.entries.forEach { time ->
                    val foods = state.foods.filter { EatingTime.fromName(it.time) == time }
                    if (foods.isNotEmpty()) {
                        item(key = "time_$time") {
                            Text(stringResource(time.labelRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(foods, key = { it.id }) { food ->
                            // Recipe names are stored in English; scanned and typed ones as they are
                            val name = if (food.mealId != null) texts.meal(food.name) else food.name
                            FoodRow(name, food, onEdit = { editingId = food.id }, onRemove = {
                                viewModel.remove(food)
                                snackbar.show(context.getString(R.string.recipes_removed, name), context.getString(R.string.recipes_undo)) {
                                    viewModel.undoRemove(food)
                                }
                            })
                        }
                    }
                }
            } else {
                item(key = "chart") { ChartCard(state.summary, state.targets, state.range, onOpenDay = viewModel::openDay) }
                if (state.water.ml > 0) item(key = "water") {
                    Fact(R.string.nutrition_drinks_average, stringResource(R.string.nutrition_drinks_of, litres(state.water.ml), litres(state.water.targetMl)))
                }
                if (state.summary.loggedDays == 0) {
                    item(key = "empty") { Hint(stringResource(R.string.nutrition_empty_period)) }
                } else {
                    item(key = "average") { TotalCard(state.summary.average, state.targets, isAverage = true, goal = state.goal) }
                    item(key = "facts") { PeriodFacts(state.summary, state.targets) }
                }
            }
            item(key = "note") { Hint(stringResource(R.string.nutrition_disclaimer)) }
        }
    }

    state.foods.find { it.id == editingId }?.let { food ->
        EditFoodSheet(
            food = food,
            shownName = if (food.mealId != null) texts.meal(food.name) else food.name,
            onDismiss = { editingId = null },
            onSave = {
                viewModel.change(it)
                editingId = null
            }
        )
    }
    if (adding) {
        AddFoodSheet(
            date = state.range.date,
            onDismiss = { adding = false },
            onAdd = {
                viewModel.add(it)
                adding = false
            }
        )
    }
}

/** Recipes that fit what is left of today, the goal, the diet and what the user likes. */
@Composable
private fun SuggestionsRow(ideas: MealSuggestions, goal: BodyGoal?, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            icon = R.drawable.food_icon_chef,
            title = stringResource(R.string.nutrition_ideas_title, stringResource(ideas.time.labelRes)),
            subtitle = when {
                ideas.targetReached -> stringResource(R.string.nutrition_ideas_light)
                goal != null -> stringResource(R.string.nutrition_ideas_goal, stringResource(goal.labelRes))
                else -> null
            }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(ideas.meals, key = { it.meal.idResponse.orEmpty() }) { idea ->
                RecipeCard(
                    title = idea.meal.strMeal,
                    image = idea.meal.strMealThumb,
                    meta = stringResource(R.string.nutrition_ideas_amounts, idea.calories, idea.protein.roundToInt()),
                    badge = idea.reason?.let { CardBadge(stringResource(it.labelRes)) },
                    onClick = { idea.meal.idResponse?.let(onOpen) }
                )
            }
        }
    }
}

@Composable
private fun PeriodPicker(range: NutritionRange, viewModel: NutritionViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(
                NutritionPeriod.DAY to R.string.nutrition_day,
                NutritionPeriod.WEEK to R.string.nutrition_week,
                NutritionPeriod.MONTH to R.string.nutrition_month,
            ).forEachIndexed { index, (period, label) ->
                SegmentedButton(
                    selected = range.period == period,
                    onClick = { viewModel.setPeriod(period) },
                    shape = SegmentedButtonDefaults.itemShape(index, 3),
                    icon = {},
                    label = { Text(stringResource(label), maxLines = 1) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = viewModel::previous) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.nutrition_previous))
            }
            Text(
                range.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = viewModel::next, enabled = range.canGoForward) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.nutrition_next))
            }
        }
    }
}

@Composable
private fun NutritionRange.label(): String {
    fun LocalDate.text(pattern: String) = format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    return when (period) {
        NutritionPeriod.DAY -> when (date) {
            today -> stringResource(R.string.kitchen_today)
            today.minusDays(1) -> stringResource(R.string.kitchen_yesterday)
            else -> date.text("EEEE d MMMM")
        }
        NutritionPeriod.WEEK -> "${from.text("d MMM")} – ${to.text("d MMM")}"
        NutritionPeriod.MONTH -> date.text("LLLL yyyy")
    }
}

@Composable
private fun NeedsPrompt(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodIcon(R.drawable.food_icon_nutrition, size = 28.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.nutrition_prompt_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.nutrition_prompt_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun NutritionCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { content() }
}

@Composable
private fun TotalCard(total: FoodTotal, targets: NutritionTargets?, isAverage: Boolean, goal: BodyGoal? = null) {
    val eaten = total.nutrition
    NutritionCard {
        if (isAverage) Text(stringResource(R.string.nutrition_average), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (targets != null) {
                CalorieRing((eaten.calories / targets.calories).toFloat())
                Spacer(Modifier.width(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.kitchen_meal_calories, eaten.calories.roundToInt()),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (targets != null) {
                    Text(
                        stringResource(R.string.nutrition_of_target, targets.calories.roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val left = (targets.calories - eaten.calories).roundToInt()
                    if (!isAverage) Text(
                        if (left >= 0) stringResource(R.string.nutrition_left, left) else stringResource(R.string.nutrition_above, -left),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NutrientBar(R.string.kitchen_meal_protein, eaten.protein, targets?.protein, MaterialTheme.colorScheme.primary)
            NutrientBar(R.string.kitchen_meal_carbs, eaten.carbs, targets?.carbs, MaterialTheme.colorScheme.tertiary)
            NutrientBar(R.string.kitchen_meal_fat, eaten.fat, targets?.fat, MaterialTheme.colorScheme.secondary)
            NutrientBar(R.string.nutrition_fibre, eaten.fibre, targets?.fibre, MaterialTheme.colorScheme.outline)
            NutrientBar(R.string.nutrition_sugar, eaten.sugar, null, MaterialTheme.colorScheme.outline)
        }
        if (isAverage && targets != null && goal != null) {
            val difference = (eaten.calories - targets.calories).roundToInt()
            val goalName = stringResource(goal.labelRes)
            Text(
                when {
                    abs(difference) <= targets.calories * 0.10 -> stringResource(R.string.nutrition_average_close, goalName)
                    difference < 0 -> stringResource(R.string.nutrition_average_below, -difference, goalName)
                    else -> stringResource(R.string.nutrition_average_above, difference, goalName)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
        if (total.isMissingNutrients) {
            Hint(stringResource(R.string.nutrition_missing, total.caloriesWithNutrients.roundToInt(), eaten.calories.roundToInt()))
        }
    }
}

@Composable
private fun CalorieRing(share: Float) {
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val area = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), area, style = stroke)
            if (share > 0f) drawArc(color, -90f, 360f * share.coerceAtMost(1f), false, Offset(inset, inset), area, style = stroke)
        }
        Text(stringResource(R.string.nutrition_percent, (share * 100).roundToInt()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NutrientBar(label: Int, grams: Double, target: Double?, color: Color) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(
                if (target == null) stringResource(R.string.kitchen_meal_grams, grams.roundToInt())
                else stringResource(R.string.nutrition_grams_of, grams.roundToInt(), target.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (target != null) LinearProgressIndicator(
            progress = { (grams / target).toFloat().coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .clearAndSetSemantics {}
        )
    }
}

@Composable
private fun FoodRow(name: String, food: FoodLog, onEdit: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kitchenCard()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.nutrition_edit_food), onClick = onEdit)
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            val protein = food.protein
            val carbs = food.carbs
            val fat = food.fat
            Text(
                if (protein != null && carbs != null && fat != null) {
                    stringResource(R.string.kitchen_meal_food_nutrients, protein.roundToInt(), carbs.roundToInt(), fat.roundToInt())
                } else stringResource(R.string.nutrition_only_calories),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(stringResource(R.string.kitchen_meal_calories, food.calories.roundToInt()), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.kitchen_remove_item, name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val ChartHeight = 160.dp

/** One bar per day, with a line at the target. Tapping a bar opens that day. */
@Composable
private fun ChartCard(summary: NutritionSummary, targets: NutritionTargets?, range: NutritionRange, onOpenDay: (LocalDate) -> Unit) {
    val top = maxOf(summary.days.maxOfOrNull { it.calories } ?: 0.0, (targets?.calories ?: 0.0) * 1.15, 1.0)
    val isWeek = range.period == NutritionPeriod.WEEK
    NutritionCard {
        Text(stringResource(R.string.nutrition_calories_per_day), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column {
            Box(Modifier.fillMaxWidth().height(ChartHeight)) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(if (isWeek) 10.dp else 2.dp)) {
                    summary.days.forEach { day -> Bar(day, (day.calories / top).toFloat(), range.today, onOpenDay, Modifier.weight(1f)) }
                }
                if (targets != null) Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(y = -ChartHeight * (targets.calories / top).toFloat())
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (isWeek) 10.dp else 0.dp)) {
                // A number for each day of a month wouldn't fit, so one for each week
                val labels = if (isWeek) summary.days.map { it.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()) to 1 }
                else summary.days.chunked(7).map { "${it.first().date.dayOfMonth}" to it.size }
                labels.forEach { (label, days) ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (isWeek) TextAlign.Center else TextAlign.Start,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(days.toFloat())
                    )
                }
            }
        }
        if (targets != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 16.dp, height = 2.dp).background(MaterialTheme.colorScheme.tertiary))
            Spacer(Modifier.width(8.dp))
            Hint(stringResource(R.string.nutrition_target_line, targets.calories.roundToInt()))
        }
    }
}

@Composable
private fun Bar(day: NutritionDay, share: Float, today: LocalDate, onOpenDay: (LocalDate) -> Unit, modifier: Modifier) {
    val date = day.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
    val amount = stringResource(R.string.kitchen_meal_calories, day.calories.roundToInt())
    Box(
        modifier
            .fillMaxHeight()
            .clickable(enabled = !day.date.isAfter(today), role = Role.Button) { onOpenDay(day.date) }
            .semantics { contentDescription = "$date: $amount" },
        contentAlignment = Alignment.BottomCenter
    ) {
        if (day.hasFood) Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(share.coerceIn(0.02f, 1f))
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (day.date == today) 0.55f else 1f))
        )
    }
}

@Composable
private fun PeriodFacts(summary: NutritionSummary, targets: NutritionTargets?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Fact(R.string.nutrition_days_logged, "${summary.loggedDays} / ${summary.days.size}")
        if (targets != null && summary.finishedDays > 0) Fact(R.string.nutrition_days_on_target, "${summary.daysOnTarget} / ${summary.finishedDays}")
        Fact(R.string.nutrition_total, stringResource(R.string.kitchen_meal_calories, summary.total.nutrition.calories.roundToInt()))
        if (summary.leavesOutToday) Hint(stringResource(R.string.nutrition_without_today))
    }
}

@Composable
internal fun Fact(label: Int, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
