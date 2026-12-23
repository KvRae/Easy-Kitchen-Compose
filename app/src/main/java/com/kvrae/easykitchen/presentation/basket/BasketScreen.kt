package com.kvrae.easykitchen.presentation.basket

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import android.net.Uri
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.utils.ADD_INGREDIENTS_ROUTE
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.presentation.ingrendient.IngredientViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.components.CustomAlertDialogWithContent
import com.kvrae.easykitchen.utils.FILTERED_MEALS_ROUTE
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import com.kvrae.easykitchen.domain.util.ingredientImageUrl
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ingredientPlaceholder
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** Items expiring within this many days are surfaced in the "Use soon" card. */
private const val USE_SOON_DAYS = 3L

/** The user's pantry: ingredients at home, with optional use-by dates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasketScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    /** Shown as the Pantry tab: no back button, insets handled by the main screen. */
    asTab: Boolean = false,
) {
    val viewModel = koinViewModel<IngredientViewModel>()
    val items by viewModel.basketItems.collectAsState()
    val today = remember { LocalDate.now() }
    var datePickerFor by remember { mutableStateOf<PantryItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val sorted = remember(items) {
        // Soonest expiry first, untracked items after, alphabetical within each.
        items.sortedWith(compareBy<PantryItem>({ it.expiryDate() ?: LocalDate.MAX }, { it.name.lowercase() }))
    }
    val useSoon = remember(items, today) {
        sorted.filter { item -> item.expiryDate()?.let { !it.isAfter(today.plusDays(USE_SOON_DAYS)) } == true }
    }

    fun findRecipes(names: List<String>) {
        if (names.isNotEmpty()) {
            navController.navigate("$FILTERED_MEALS_ROUTE/${Uri.encode(names.joinToString(","))}")
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .then(if (asTab) Modifier else Modifier.systemBarsPadding()),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.kitchen_pantry_title),
                subtitle = if (items.isEmpty()) stringResource(R.string.kitchen_pantry_subtitle_empty)
                else pluralStringResource(R.plurals.kitchen_pantry_count, items.size, items.size),
                onBack = if (asTab) null else ({ navController.popBackStack() }),
            ) {
                    HeaderAction(Icons.Rounded.Add, contentDescription = stringResource(R.string.kitchen_pantry_add_ingredients), onClick = {
                        navController.navigate(ADD_INGREDIENTS_ROUTE)
                    })
                    Box {
                        var showScanMenu by remember { mutableStateOf(false) }
                        HeaderAction(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.kitchen_pantry_scan), onClick = { showScanMenu = true })
                        DropdownMenu(expanded = showScanMenu, onDismissRequest = { showScanMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.kitchen_scan_fridge)) },
                                leadingIcon = { Icon(Icons.Rounded.Kitchen, contentDescription = null) },
                                onClick = {
                                    showScanMenu = false
                                    navController.navigate(FOOD_SCAN_ROUTE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.kitchen_scan_receipt)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) },
                                onClick = {
                                    showScanMenu = false
                                    navController.navigate("$FOOD_SCAN_ROUTE?source=RECEIPT")
                                }
                            )
                        }
                    }
                    if (items.isNotEmpty()) {
                        HeaderAction(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.kitchen_pantry_empty_action), onClick = { confirmClear = true })
                    }
            }
        }
    ) { paddingValues ->
        if (items.isEmpty()) {
            EmptyPantryContent(
                modifier = Modifier.padding(paddingValues),
                onBackClick = { navController.navigate(ADD_INGREDIENTS_ROUTE) },
                onScanClick = { navController.navigate(FOOD_SCAN_ROUTE) },
                onScanReceiptClick = { navController.navigate("$FOOD_SCAN_ROUTE?source=RECEIPT") }
            )
        } else {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (useSoon.isNotEmpty()) {
                        item(key = "use_soon") {
                            UseSoonCard(items = useSoon, onFindRecipes = { findRecipes(useSoon.map { it.name }) })
                        }
                    }
                    items(sorted, key = { it.key }) { item ->
                        PantryItemCard(
                            item = item,
                            today = today,
                            onExpiryClick = { datePickerFor = item },
                            onRemove = { viewModel.removeFromBasket(item.key) }
                        )
                    }
                }
                FindRecipesBar(count = items.size, onFindRecipes = { findRecipes(items.map { it.name }) })
            }
        }
    }

    datePickerFor?.let { item ->
        ExpiryDatePicker(
            initial = item.expiryDate(),
            today = today,
            onDismiss = { datePickerFor = null },
            onConfirm = { date ->
                viewModel.setExpiry(item.key, date)
                datePickerFor = null
            }
        )
    }

    if (confirmClear) {
        CustomAlertDialogWithContent(
            onDismiss = { confirmClear = false },
            title = stringResource(R.string.kitchen_pantry_clear_title),
            confirmText = stringResource(R.string.kitchen_pantry_clear_confirm),
            dismissText = stringResource(R.string.kitchen_cancel),
            onConfirm = {
                viewModel.clearBasket()
                confirmClear = false
            },
            content = { Text(pluralStringResource(R.plurals.kitchen_pantry_clear_body, items.size, items.size)) }
        )
    }
}

private fun PantryItem.expiryDate(): LocalDate? = expiresOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

@Composable
private fun UseSoonCard(items: List<PantryItem>, onFindRecipes: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.kitchen_pantry_use_soon),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = items.map { LocalRecipeTexts.current.ingredient(it.name) }.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onFindRecipes, shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.kitchen_pantry_recipes_that_use_them))
            }
        }
    }
}

@Composable
private fun PantryItemCard(
    item: PantryItem,
    today: LocalDate,
    onExpiryClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = ingredientImageUrl(item.name),
            placeholder = ingredientPlaceholder(item.name),
            error = ingredientPlaceholder(item.name),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                .padding(6.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = LocalRecipeTexts.current.ingredient(item.name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            ExpiryChip(date = item.expiryDate(), today = today, onClick = onExpiryClick)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.kitchen_remove_item, LocalRecipeTexts.current.ingredient(item.name)))
        }
    }
}

@Composable
private fun ExpiryChip(date: LocalDate?, today: LocalDate, onClick: () -> Unit) {
    val days = date?.let { ChronoUnit.DAYS.between(today, it) }
    val (label, color) = when {
        days == null -> stringResource(R.string.kitchen_expiry_add) to MaterialTheme.colorScheme.onSurfaceVariant
        days < 0 -> pluralStringResource(R.plurals.kitchen_expiry_expired, (-days).toInt(), (-days).toInt()) to
            MaterialTheme.colorScheme.error
        days == 0L -> stringResource(R.string.kitchen_expiry_today) to MaterialTheme.colorScheme.error
        days == 1L -> stringResource(R.string.kitchen_expiry_tomorrow) to MaterialTheme.colorScheme.tertiary
        days <= USE_SOON_DAYS -> pluralStringResource(R.plurals.kitchen_expiry_within, days.toInt(), days.toInt()) to
            MaterialTheme.colorScheme.tertiary
        else -> stringResource(
            R.string.kitchen_expiry_use_by,
            date?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.getDefault())).orEmpty()
        ) to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(if (days != null && days <= USE_SOON_DAYS) color.copy(alpha = 0.12f) else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Event, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpiryDatePicker(
    initial: LocalDate?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate?) -> Unit,
) {
    // DatePicker works in UTC millis.
    fun LocalDate.toMillis() = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today.plusDays(3)).toMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today.toMillis()
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() })
            }) { Text(stringResource(R.string.kitchen_save)) }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onConfirm(null) }) { Text(stringResource(R.string.kitchen_expiry_remove_date)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.kitchen_cancel)) }
            }
        }
    ) {
        DatePicker(state = state, title = { Text(stringResource(R.string.kitchen_expiry_picker_title), modifier = Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

@Composable
private fun FindRecipesBar(count: Int, onFindRecipes: () -> Unit) {
    Button(
        onClick = onFindRecipes,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (isShortWindow()) 4.dp else 12.dp)
            .height(if (isShortWindow()) 44.dp else 56.dp),
        shape = androidx.compose.foundation.shape.CircleShape
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            pluralStringResource(R.plurals.kitchen_pantry_what_can_i_cook, count, count),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EmptyPantryContent(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onScanClick: () -> Unit = {},
    onScanReceiptClick: () -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isShortWindow()) 12.dp else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!isShortWindow()) {
                Icon(
                    imageVector = Icons.Rounded.Kitchen,
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            Text(
                text = stringResource(R.string.kitchen_pantry_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.kitchen_pantry_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onScanClick, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kitchen_scan_fridge))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onScanReceiptClick, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kitchen_scan_receipt))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onBackClick) {
                Text(stringResource(R.string.kitchen_pantry_pick_from_list))
            }
        }
    }
}
