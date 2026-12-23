package com.kvrae.easykitchen.presentation.journal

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import com.kvrae.easykitchen.presentation.miscellaneous.kit.mealPlaceholder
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
    var toDelete by remember { mutableStateOf<CookLog?>(null) }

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "streak") { StreakCard(stats) }
            item(key = "tiles") { StatTiles(stats) }
            if (stats.cuisines.isNotEmpty()) item(key = "cuisines") { CuisinesCard(stats) }
            byMonth.forEach { (month, entries) ->
                item(key = "month_${month ?: "unknown"}") {
                    Text(
                        text = month?.let {
                            "${it.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${it.year}"
                        } ?: stringResource(R.string.kitchen_journal_earlier),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(entries, key = { it.id }) { log ->
                    LogRow(
                        log = log,
                        onClick = { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/${log.mealId}") },
                        onDelete = { toDelete = log }
                    )
                }
            }
        }
    }

    toDelete?.let { log ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.kitchen_journal_remove_title)) },
            text = { Text(stringResource(R.string.kitchen_journal_remove_body, LocalRecipeTexts.current.meal(log.mealName), log.cookedOn)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(log.id)
                    toDelete = null
                }) { Text(stringResource(R.string.kitchen_remove)) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.kitchen_cancel)) } }
        )
    }
}

@Composable
private fun StreakCard(stats: CookingStats) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (stats.currentStreak > 0) Color(0xFFFF7043) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = pluralStringResource(R.plurals.kitchen_journal_streak, stats.currentStreak, stats.currentStreak),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = when {
                        stats.currentStreak == 0 -> stringResource(R.string.kitchen_journal_streak_start)
                        !stats.cookedToday -> stringResource(R.string.kitchen_journal_streak_keep)
                        else -> pluralStringResource(R.plurals.kitchen_journal_streak_best, stats.longestStreak, stats.longestStreak)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun StatTiles(stats: CookingStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(stringResource(R.string.kitchen_journal_stat_meals), stats.totalCooked.toString(), Modifier.weight(1f))
        StatTile(stringResource(R.string.kitchen_plan_this_week), stats.cookedThisWeek.toString(), Modifier.weight(1f))
        StatTile(stringResource(R.string.kitchen_journal_stat_recipes), stats.distinctRecipes.toString(), Modifier.weight(1f))
        StatTile(stringResource(R.string.kitchen_journal_stat_avg_rating), stats.averageRating?.let { "%.1f".format(it) } ?: "–", Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CuisinesCard(stats: CookingStats) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                pluralStringResource(R.plurals.kitchen_journal_cuisines_explored, stats.cuisines.size, stats.cuisines.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            stats.favourite?.let { (name, times) ->
                Text(
                    stringResource(R.string.kitchen_journal_favourite, name, times),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.cuisines.forEach { (area, count) ->
                    SuggestionChip(onClick = {}, label = { Text(if (count > 1) "$area · $count" else area) })
                }
            }
        }
    }
}

@Composable
private fun LogRow(log: CookLog, onClick: () -> Unit, onDelete: () -> Unit) {
    val dateLabel = remember(log.cookedOn) {
        runCatching { LocalDate.parse(log.cookedOn).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) }
            .getOrDefault(log.cookedOn)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = log.image,
            placeholder = mealPlaceholder(log.mealName),
            error = mealPlaceholder(log.mealName),
            contentDescription = null,
            contentScale = ContentScale.Crop,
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
        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
