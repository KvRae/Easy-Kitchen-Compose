package com.kvrae.easykitchen.presentation.nutrition

import com.kvrae.easykitchen.domain.model.GoalWeightProblem
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.ActivityLevel
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.DailyNeeds
import com.kvrae.easykitchen.domain.model.NeedsNote
import com.kvrae.easykitchen.domain.model.Sex
import com.kvrae.easykitchen.domain.usecases.CalculateDailyNeedsUseCase
import com.kvrae.easykitchen.domain.util.toTypedNumber
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/** Works out what the user needs in a day from their body, activity and goal. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionNeedsScreen(navController: NavController) {
    val viewModel = koinViewModel<NutritionViewModel>()
    val saved by viewModel.profile.collectAsState()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()

    var sex by rememberSaveable { mutableStateOf<Sex?>(null) }
    var birthYear by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var activity by rememberSaveable { mutableStateOf<ActivityLevel?>(null) }
    var goal by rememberSaveable { mutableStateOf(BodyGoal.MAINTAIN) }
    var goalWeight by rememberSaveable { mutableStateOf("") }
    var isFilled by rememberSaveable { mutableStateOf(false) }

    // Once, so it never replaces what the user is typing
    LaunchedEffect(saved) {
        val profile = saved ?: return@LaunchedEffect
        if (isFilled) return@LaunchedEffect
        isFilled = true
        sex = profile.sex
        birthYear = profile.birthYear.toString()
        height = profile.heightCm.short()
        weight = profile.weightKg.short()
        activity = profile.activity
        goal = profile.goal
        goalWeight = profile.goalWeightKg?.short().orEmpty()
    }

    val thisYear = LocalDate.now().year
    val year = birthYear.toTypedNumber()?.toInt()
    val age = year?.let { thisYear - it }
    val cm = height.toTypedNumber()
    val kg = weight.toTypedNumber()
    val hasGoalWeight = goal == BodyGoal.LOSE || goal == BodyGoal.GAIN
    val goalKg = goalWeight.toTypedNumber().takeIf { hasGoalWeight }
    val profile = BodyProfile(
        sex = sex ?: Sex.FEMALE, birthYear = year ?: 0, heightCm = cm ?: 0.0, weightKg = kg ?: 0.0,
        activity = activity ?: ActivityLevel.LOW, goal = goal, goalWeightKg = goalKg
    ).takeIf { sex != null && activity != null }
    val needs = profile?.let(viewModel::needsOf)
    val isMinor = age != null && age in 0 until CalculateDailyNeedsUseCase.AGES.first

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.nutrition_needs_title),
                subtitle = stringResource(R.string.nutrition_needs_subtitle),
                onBack = { navController.popBackStack() }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Title(R.string.nutrition_about_you)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { option ->
                    FilterChip(selected = sex == option, onClick = { sex = option }, label = { Text(stringResource(option.labelRes)) })
                }
            }
            NumberField(
                R.string.nutrition_birth_year, birthYear,
                isError = birthYear.length >= 4 && !isMinor && age !in CalculateDailyNeedsUseCase.AGES,
                Modifier.fillMaxWidth()
            ) { birthYear = it.take(4) }
            if (isMinor) Text(stringResource(R.string.nutrition_adults_only), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    R.string.nutrition_height, height,
                    isError = height.length >= 3 && (cm == null || cm !in CalculateDailyNeedsUseCase.HEIGHTS), Modifier.weight(1f)
                ) { height = it }
                NumberField(
                    R.string.nutrition_weight, weight,
                    isError = weight.length >= 2 && (kg == null || kg !in CalculateDailyNeedsUseCase.WEIGHTS), Modifier.weight(1f)
                ) { weight = it }
            }

            Title(R.string.nutrition_activity)
            ActivityLevel.entries.forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .selectable(selected = activity == option, role = Role.RadioButton) { activity = option }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = activity == option, onClick = null, modifier = Modifier.padding(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(option.labelRes), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(stringResource(option.hintRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Title(R.string.nutrition_goal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyGoal.entries.forEach { option ->
                    FilterChip(selected = goal == option, onClick = { goal = option }, label = { Text(stringResource(option.labelRes)) })
                }
            }

            if (hasGoalWeight && needs?.note != NeedsNote.UNDERWEIGHT) {
                val problem = needs?.goalWeightProblem
                NumberField(R.string.nutrition_goal_weight, goalWeight, isError = problem != null, Modifier.fillMaxWidth()) { goalWeight = it }
                if (problem != null) Text(
                    stringResource(
                        when (problem) {
                            GoalWeightProblem.TOO_LOW -> R.string.nutrition_goal_weight_low
                            GoalWeightProblem.TOO_HIGH -> R.string.nutrition_goal_weight_high
                            GoalWeightProblem.NOT_BELOW -> R.string.nutrition_goal_weight_not_below
                            GoalWeightProblem.NOT_ABOVE -> R.string.nutrition_goal_weight_not_above
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (goal == BodyGoal.BUILD_MUSCLE) Text(stringResource(R.string.nutrition_muscle_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (needs != null) NeedsCard(needs)
            Button(
                onClick = {
                    scope.launch {
                        viewModel.saveProfile(profile?.copy(goalWeightKg = goalKg.takeIf { needs?.goalWeightProblem == null }))
                        snackbar.show(context.getString(R.string.nutrition_saved))
                        navController.popBackStack()
                    }
                },
                enabled = needs != null && (needs.goalWeightProblem == null || needs.note == NeedsNote.UNDERWEIGHT),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(stringResource(R.string.nutrition_use_targets)) }
            if (saved != null) TextButton(
                onClick = {
                    val removed = saved
                    scope.launch {
                        viewModel.saveProfile(null)
                        snackbar.show(context.getString(R.string.nutrition_forgotten), context.getString(R.string.recipes_undo)) { viewModel.saveProfile(removed) }
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.nutrition_forget)) }
            Text(stringResource(R.string.nutrition_update_weight), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.nutrition_needs_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Double.short(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()

@Composable
private fun Title(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun NeedsCard(needs: DailyNeeds) {
    val targets = needs.targets
    fun one(value: Double) = String.format(Locale.getDefault(), "%.1f", value)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            .padding(20.dp)
    ) {
        Text(stringResource(R.string.nutrition_your_day), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.kitchen_meal_calories, targets.calories.roundToInt()), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        needs.note?.let { note ->
            Text(
                stringResource(if (note == NeedsNote.UNDERWEIGHT) R.string.nutrition_note_underweight else R.string.nutrition_note_minimum),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        needs.weeksToGoal?.let { Fact(R.string.nutrition_weeks_to_goal, "≈ $it") }
        Fact(R.string.kitchen_meal_protein, stringResource(R.string.kitchen_meal_grams, targets.protein.roundToInt()))
        Fact(R.string.kitchen_meal_carbs, stringResource(R.string.kitchen_meal_grams, targets.carbs.roundToInt()))
        Fact(R.string.kitchen_meal_fat, stringResource(R.string.kitchen_meal_grams, targets.fat.roundToInt()))
        Fact(R.string.nutrition_fibre, stringResource(R.string.kitchen_meal_grams, targets.fibre.roundToInt()))
        Fact(R.string.nutrition_water, stringResource(R.string.nutrition_litres, one(needs.waterLitres)))
        Fact(R.string.nutrition_maintenance, stringResource(R.string.kitchen_meal_calories, needs.maintenanceCalories.roundToInt()))
        Fact(R.string.nutrition_resting, stringResource(R.string.kitchen_meal_calories, needs.restingCalories.roundToInt()))
        Fact(R.string.nutrition_bmi, one(needs.bmi))
        Fact(
            R.string.nutrition_healthy_weight,
            stringResource(R.string.nutrition_kg_range, needs.healthyWeightKg.start.roundToInt(), needs.healthyWeightKg.endInclusive.roundToInt())
        )
    }
}
