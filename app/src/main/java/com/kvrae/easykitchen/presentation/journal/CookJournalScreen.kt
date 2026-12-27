package com.kvrae.easykitchen.presentation.journal

import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCardRow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardDivider
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalContext
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import androidx.compose.ui.draw.alpha
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePhoto
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookJournalScreen(navController: NavController) {
    val viewModel = koinViewModel<CookJournalViewModel>()
    val logs by viewModel.logs.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val texts = LocalRecipeTexts.current

    val byMonth = remember(logs) {
        logs.groupBy { runCatching { LocalDate.parse(it.cookedOn).withDayOfMonth(1) }.getOrNull() }
    }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.kitchen_journal_title),
                subtitle = if (stats.totalCooked == 0) stringResource(R.string.kitchen_journal_subtitle_empty)
                else pluralStringResource(R.plurals.kitchen_journal_meals_cooked, stats.totalCooked, stats.totalCooked),
                onBack = { navController.popBackStack() }
            )
        }
    ) { padding ->
        if (logs.isEmpty()) {
            EmptyJournal(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp)
        ) {
            item(key = "stats") { StatsCard(stats) }
            if (stats.cuisines.isNotEmpty()) item(key = "cuisines") { CuisinesCard(stats, Modifier.padding(top = 16.dp)) }
            byMonth.forEach { (month, entries) ->
                item(key = "month_${month ?: "unknown"}") {
                    Text(
                        text = month?.let {
                            "${it.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${it.year}"
                        } ?: stringResource(R.string.kitchen_journal_earlier),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                    )
                }
                itemsIndexed(entries, key = { _, log -> log.id }) { index, log ->
                    LogRow(
                        log = log,
                        modifier = Modifier.kitchenCardRow(isFirst = index == 0, isLast = index == entries.lastIndex),
                        onClick = { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/${log.mealId}") },
                        onDelete = {
                            viewModel.delete(log.id)
                            snackbar.show(context.getString(R.string.recipes_removed, texts.meal(log.mealName)), context.getString(R.string.recipes_undo)) {
                                viewModel.undoDelete(log)
                            }
                        }
                    )
                }
            }
        }
    }
}

/** The streak, then the counts, in one card. */
@Composable
private fun StatsCard(stats: CookingStats) {
    KitchenCard {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pale until a streak starts
            FoodIcon(R.drawable.food_icon_flame, Modifier.alpha(if (stats.currentStreak > 0) 1f else 0.4f), size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(R.plurals.kitchen_journal_streak, stats.currentStreak, stats.currentStreak),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        stats.currentStreak == 0 -> stringResource(R.string.kitchen_journal_streak_start)
                        !stats.cookedToday -> stringResource(R.string.kitchen_journal_streak_keep)
                        else -> pluralStringResource(R.plurals.kitchen_journal_streak_best, stats.longestStreak, stats.longestStreak)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        CardDivider()
        Row(Modifier.padding(horizontal = 8.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(stringResource(R.string.kitchen_journal_stat_meals), stats.totalCooked.toString())
            Stat(stringResource(R.string.kitchen_plan_this_week), stats.cookedThisWeek.toString())
            Stat(stringResource(R.string.kitchen_journal_stat_recipes), stats.distinctRecipes.toString())
            Stat(stringResource(R.string.kitchen_journal_stat_avg_rating), stats.averageRating?.let { "%.1f".format(it) } ?: "–")
        }
    }
}

@Composable
private fun RowScope.Stat(label: String, value: String) {
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CuisinesCard(stats: CookingStats, modifier: Modifier = Modifier) {
    val texts = LocalRecipeTexts.current
    KitchenCard(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                pluralStringResource(R.plurals.kitchen_journal_cuisines_explored, stats.cuisines.size, stats.cuisines.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            stats.favourite?.let { (name, times) ->
                Text(
                    stringResource(R.string.kitchen_journal_favourite, texts.meal(name), times),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.cuisines.forEach { (cuisine, count) ->
                    val area = texts.area(cuisine)
                    SuggestionChip(onClick = {}, label = { Text(if (count > 1) "$area · $count" else area) })
                }
            }
        }
    }
}

@Composable
private fun LogRow(log: CookLog, onClick: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val locale = Locale.getDefault()
    val dateLabel = remember(log.cookedOn, locale) {
        runCatching { LocalDate.parse(log.cookedOn).format(DateTimeFormatter.ofPattern("EEE d MMM", locale)) }
            .getOrDefault(log.cookedOn)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecipePhoto(
            url = log.image,
            title = log.mealName,
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(LocalRecipeTexts.current.meal(log.mealName), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                log.rating?.let { stars ->
                    Spacer(Modifier.width(8.dp))
                    repeat(stars) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                    }
                }
            }
            log.note?.let {
                Text(
                    "“$it”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.kitchen_journal_remove_entry), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyJournal(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FoodIcon(R.drawable.food_icon_journal, size = 88.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.kitchen_journal_empty_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.kitchen_journal_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
