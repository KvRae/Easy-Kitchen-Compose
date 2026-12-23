package com.kvrae.easykitchen.presentation.cook

import kotlinx.coroutines.Job
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import androidx.compose.foundation.layout.navigationBarsPadding
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Hands-busy cooking view: one step per page in large type, the screen kept awake,
 * and one-tap timers for durations found in each step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookModeScreen(navController: NavController, meal: MealDetail) {
    val viewModel = koinViewModel<CookModeViewModel>()
    LaunchedEffect(meal.id) { viewModel.load(meal) }
    val steps by viewModel.steps.collectAsState()
    val timers by viewModel.timers.collectAsState()
    val checked by viewModel.checkedIngredients.collectAsState()

    val pagerState = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    var showIngredients by rememberSaveable { mutableStateOf(false) }
    val snackbar = LocalAppSnackbar.current
    var leaveQuestion by remember { mutableStateOf<Job?>(null) }
    var showLogCooked by remember { mutableStateOf(false) }
    var showChef by rememberSaveable { mutableStateOf(false) }
    val chefViewModel = koinViewModel<CookChefViewModel>()
    val chefExchanges by chefViewModel.exchanges.collectAsState()
    val chefLimit by chefViewModel.limit.collectAsState()
    val journalViewModel = koinViewModel<com.kvrae.easykitchen.presentation.journal.CookJournalViewModel>()
    val caloriesPerServing by remember(meal.id) { journalViewModel.caloriesPerServing(meal) }.collectAsState(initial = null)
    val context = LocalContext.current

    val short = isShortWindow()
    val texts = LocalRecipeTexts.current
    // Timers are found in the English steps; only the text on screen is translated.
    val shownSteps = remember(texts, steps) { texts.steps(meal.id, steps.map { it.text }) }
    val stepsAreTranslated = texts.hasSteps(meal.id)

    KeepScreenOn()

    LaunchedEffect(Unit) {
        viewModel.finished.collect { alertTimerDone(context) }
    }

    val hasActiveTimers = timers.any { it.isRunning }
    fun askToLeave() {
        val question = "${context.getString(R.string.kitchen_cook_leave_title)} ${context.getString(R.string.kitchen_cook_leave_body)}"
        leaveQuestion = snackbar.show(question, context.getString(R.string.kitchen_cook_leave)) { navController.popBackStack() }
    }
    // Left on another screen, its button would close that one
    DisposableEffect(Unit) { onDispose { leaveQuestion?.cancel() } }
    fun exit() {
        if (hasActiveTimers) askToLeave() else navController.popBackStack()
    }
    BackHandler(enabled = hasActiveTimers) { askToLeave() }

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = if (short) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = ::exit) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.kitchen_cook_exit)) }
                },
                title = {
                    Column {
                        Text(
                            texts.meal(meal.name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (steps.isNotEmpty()) {
                            Text(
                                stringResource(R.string.kitchen_cook_step_of, pagerState.currentPage + 1, steps.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { showIngredients = true }) {
                        FoodIcon(R.drawable.food_icon_basket, size = 20.dp, tint = LocalContentColor.current)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.kitchen_cook_ingredients))
                    }
                }
            )
        },
        bottomBar = {
            if (steps.isNotEmpty()) {
                val isFirst = pagerState.currentPage == 0
                val isLast = pagerState.currentPage == steps.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = if (short) 4.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        enabled = !isFirst,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (short) 44.dp else 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.kitchen_cook_back))
                    }
                    Button(
                        onClick = {
                            if (isLast) {
                                if (hasActiveTimers) askToLeave() else showLogCooked = true
                            }
                            else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(if (short) 44.dp else 56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(if (isLast) R.string.kitchen_cook_finish else R.string.kitchen_cook_next))
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            if (isLast) Icons.Rounded.Done else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (steps.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.kitchen_cook_no_steps), style = MaterialTheme.typography.bodyLarge)
                }
                return@Column
            }
            LinearProgressIndicator(
                progress = { (pagerState.currentPage + 1f) / steps.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            if (timers.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(timers, key = { it.id }) { timer ->
                        TimerCard(
                            timer = timer,
                            onPause = { viewModel.pause(timer.id) },
                            onResume = { viewModel.resume(timer.id) },
                            onAddMinute = { viewModel.addMinute(timer.id) },
                            onCancel = { viewModel.cancel(timer.id) },
                        )
                    }
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 16.dp
            ) { page ->
                StepPage(
                    index = page,
                    step = steps[page].copy(text = shownSteps[page]),
                    onAskChef = {
                        chefViewModel.refreshLimit()
                        showChef = true
                    },
                    onStartTimer = { detected ->
                        viewModel.startTimer(context.getString(R.string.kitchen_cook_timer_label, page + 1, if (stepsAreTranslated) formatClock(detected.seconds * 1000L) else detected.text), detected.seconds)
                    }
                )
            }
        }
    }

    if (showChef) {
        ModalBottomSheet(
            onDismissRequest = { showChef = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            val stepIndex = pagerState.currentPage
            AskChefSheet(
                stepNumber = stepIndex + 1,
                exchanges = chefExchanges,
                limit = chefLimit,
                onAsk = { question -> chefViewModel.ask(meal, steps.map { it.text }, stepIndex, question) },
                onOpen = navController::navigate
            )
        }
    }

    if (showIngredients) {
        ModalBottomSheet(onDismissRequest = { showIngredients = false }) {
            IngredientsChecklist(meal = meal, checked = checked, onToggle = viewModel::toggleIngredient)
        }
    }

    if (showLogCooked) {
        com.kvrae.easykitchen.presentation.journal.LogCookedDialog(
            mealName = texts.meal(meal.name),
            today = journalViewModel.today,
            dismissLabel = stringResource(R.string.kitchen_cook_skip),
            onDismiss = {
                showLogCooked = false
                navController.popBackStack()
            },
            caloriesPerServing = caloriesPerServing,
            onSave = { day, rating, note, servings, time ->
                journalViewModel.log(meal, day, rating, note, servings, time)
                snackbar.show(context.getString(R.string.kitchen_journal_logged))
                showLogCooked = false
                navController.popBackStack()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPage(
    index: Int,
    step: CookStep,
    onAskChef: () -> Unit,
    onStartTimer: (com.kvrae.easykitchen.domain.util.DetectedTimer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = if (isShortWindow()) 8.dp else 16.dp)
    ) {
        Text(
            stringResource(R.string.kitchen_cook_step_number, index + 1),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            step.text,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 36.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (step.timers.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                step.timers.forEach { timer ->
                    AssistChip(
                        onClick = { onStartTimer(timer) },
                        label = { Text(stringResource(R.string.kitchen_cook_start_timer, formatClock(timer.seconds * 1000L))) },
                        leadingIcon = { FoodIcon(R.drawable.food_icon_timer, size = 20.dp) }
                    )
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        FilledTonalButton(onClick = onAskChef, shape = CircleShape) {
            FoodIcon(R.drawable.food_icon_chef, size = 20.dp, tint = LocalContentColor.current)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.kitchen_cook_chef_button), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TimerCard(
    timer: CookTimer,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddMinute: () -> Unit,
    onCancel: () -> Unit,
) {
    val done = timer.isFinished
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (done) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
            Row(Modifier.width(150.dp), verticalAlignment = Alignment.CenterVertically) {
                FoodIcon(R.drawable.food_icon_timer, size = 18.dp, tint = LocalContentColor.current)
                Spacer(Modifier.width(6.dp))
                Text(
                    timer.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                if (done) stringResource(R.string.kitchen_cook_timer_done) else formatClock(timer.remainingMillis),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!done) {
                    IconButton(onClick = if (timer.isRunning) onPause else onResume, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (timer.isRunning) R.string.kitchen_cook_pause else R.string.kitchen_cook_resume)
                        )
                    }
                }
                TextButton(onClick = onAddMinute) { Text(stringResource(R.string.kitchen_cook_add_minute)) }
                IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(if (done) R.string.kitchen_cook_dismiss else R.string.kitchen_cook_cancel_timer))
                }
            }
        }
    }
}

@Composable
private fun IngredientsChecklist(meal: MealDetail, checked: Set<Int>, onToggle: (Int) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
        item {
            Text(stringResource(R.string.kitchen_cook_ingredients), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.kitchen_cook_tick_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
        items(meal.ingredients.size) { index ->
            val isChecked = index in checked
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggle(index) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = isChecked, onCheckedChange = { onToggle(index) })
                Text(
                    LocalRecipeTexts.current.ingredient(meal.ingredients[index]),
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (isChecked) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f)
                )
                meal.measures.getOrNull(index)?.let {
                    Text(
                        LocalRecipeTexts.current.measure(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/** Keeps the display awake while cook mode is on screen. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    val prefs = org.koin.compose.koinInject<com.kvrae.easykitchen.utils.UserPreferencesManager>()
    val enabled by prefs.keepScreenOnWhileCooking.collectAsState(initial = true)
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/** Plays the alarm sound and vibrates for a few seconds. */
private suspend fun alertTimerDone(context: Context) {
    val vibrator = context.getSystemService(Vibrator::class.java)
    vibrator?.takeIf { it.hasVibrator() }?.vibrate(
        VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 400), -1)
    )
    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val ringtone = uri?.let { RingtoneManager.getRingtone(context, it) } ?: return
    ringtone.audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    try {
        ringtone.play()
        delay(4_000)
    } finally {
        ringtone.stop()
    }
}
