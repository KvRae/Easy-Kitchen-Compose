package com.kvrae.easykitchen.presentation.meal_detail

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import com.kvrae.easykitchen.presentation.community.ReportRecipeSheet
import com.kvrae.easykitchen.presentation.community.ReportRecipeViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCardColor
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ActionTile
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardDivider
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import com.kvrae.easykitchen.domain.model.Nutrition
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import androidx.annotation.DrawableRes
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePhoto
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ShimmerImage
import androidx.compose.runtime.rememberUpdatedState
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import androidx.compose.ui.unit.Dp
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import com.kvrae.easykitchen.data.remote.dto.RecipeCredit
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import com.kvrae.easykitchen.presentation.diet.summaryText
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RestaurantMenu
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.DietCheck
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.RecipeCookHistory
import com.kvrae.easykitchen.domain.util.RecipeShareText
import com.kvrae.easykitchen.domain.util.MeasureScaler
import com.kvrae.easykitchen.domain.util.RecipeStepParser
import com.kvrae.easykitchen.domain.util.RecipeTimeDisplay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import com.kvrae.easykitchen.presentation.journal.CookJournalViewModel
import com.kvrae.easykitchen.presentation.journal.LogCookedDialog
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.planner.AddToPlanDialog
import com.kvrae.easykitchen.presentation.planner.MealPlannerViewModel
import com.kvrae.easykitchen.presentation.share.RecipeSharer
import com.kvrae.easykitchen.utils.COOK_MODE_ROUTE
import com.kvrae.easykitchen.utils.openUrl
import com.kvrae.easykitchen.utils.openYoutube
import com.kvrae.easykitchen.domain.util.IngredientImageSize
import com.kvrae.easykitchen.domain.util.ingredientImageUrl
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ingredientPlaceholder
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val HeroHeight = 380.dp
internal val ShortHeroHeight = 220.dp
private val SheetOverlap = 32.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealDetailsScreen(
    navController: NavController,
    meal: MealDetail,
    context: Context = LocalContext.current
) {
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val savedMealIds by mealsViewModel.savedMealIds.collectAsState()
    val isFavorite = savedMealIds.contains(meal.id)

    val plannerViewModel = koinViewModel<MealPlannerViewModel>()
    val journalViewModel = koinViewModel<CookJournalViewModel>()
    val recipeInfoViewModel = koinViewModel<RecipeInfoViewModel>()

    val cookHistory by remember(meal.id) {
        journalViewModel.historyFor(meal.id.orEmpty())
    }.collectAsState(initial = null)
    val recipeInfo by recipeInfoViewModel.info.collectAsState()
    val dietCheck by recipeInfoViewModel.dietCheck.collectAsState()
    val dietProfile by recipeInfoViewModel.profile.collectAsState()
    val atHome by recipeInfoViewModel.atHome.collectAsState()
    LaunchedEffect(meal.id) { recipeInfoViewModel.load(meal) }

    val texts = LocalRecipeTexts.current
    val currentTexts by rememberUpdatedState(texts)
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbar = LocalAppSnackbar.current
    LaunchedEffect(Unit) { plannerViewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context)) } }
    LaunchedEffect(Unit) { journalViewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context)) } }
    LaunchedEffect(Unit) { recipeInfoViewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(context, currentTexts)) } }

    var showAddToPlan by remember { mutableStateOf(false) }
    var showLogCooked by remember { mutableStateOf(false) }
    val reportViewModel = koinViewModel<ReportRecipeViewModel>()
    var showReport by rememberSaveable(meal.id) { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Ticked ingredients and finished steps: purely a cooking aid, kept across rotation.
    var gathered by rememberSaveable(meal.id) { mutableStateOf(setOf<Int>()) }
    var doneSteps by rememberSaveable(meal.id) { mutableStateOf(setOf<Int>()) }
    val steps = remember(meal.instructions) { RecipeStepParser.parse(meal.instructions) }

    // Servings: people when the server told us the yield, otherwise a batch multiplier.
    val baseServings = recipeInfo?.servings?.takeIf { it in 1..50 }
    var servings by rememberSaveable(meal.id) { mutableStateOf<Int?>(null) }
    var multiplierIndex by rememberSaveable(meal.id) { mutableStateOf(1) }
    val people = servings ?: baseServings
    val factor = if (baseServings != null && people != null) people.toDouble() / baseServings else MULTIPLIERS[multiplierIndex]
    val servingsLabel = when {
        people != null -> pluralStringResource(R.plurals.recipes_servings_count, people, people)
        else -> "×" + MeasureScaler.format(MULTIPLIERS[multiplierIndex])
    }
    val canDecrease = if (people != null) people > 1 else multiplierIndex > 0
    val canIncrease = if (people != null) people < 24 else multiplierIndex < MULTIPLIERS.lastIndex
    val onDecrease = { if (people != null) servings = people - 1 else multiplierIndex -= 1 }
    val onIncrease = { if (people != null) servings = people + 1 else multiplierIndex += 1 }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val short = isShortWindow()
    val heroHeight = if (short) ShortHeroHeight else HeroHeight
    val collapseRangePx = with(density) { (heroHeight - 120.dp).toPx() }
    val collapse by remember(collapseRangePx) { derivedStateOf { (scrollState.value / collapseRangePx).coerceIn(0f, 1f) } }

    val share: () -> Unit = {
        isSharing = true
        scope.launch {
            val facts = recipeInfo?.let {
                val level = recipeLevelRes(it.difficulty)?.let { level -> context.getString(level) }
                RecipeShareText.facts(it.totalMinutes, level, it.caloriesPerServing, RecipeSharer.labels(context))
            }.orEmpty()
            try {
                RecipeSharer.share(context, texts.meal(meal), facts, isTranslated = !texts.isEnglish)
            } finally {
                isSharing = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomActionBar(
                canCook = steps.isNotEmpty(),
                onStartCooking = { navController.navigate("$COOK_MODE_ROUTE/${meal.id}") },
                onAddToPlan = { showAddToPlan = true }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Hero(meal = meal, height = heroHeight, scrollPx = scrollState.value, collapse = collapse)

                Column(
                    modifier = Modifier
                        .offset(y = -SheetOverlap)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = SheetOverlap, topEnd = SheetOverlap))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    recipeInfo?.let { FactsStrip(it) }
                    DietBanner(check = dietCheck, profile = dietProfile)
                    cookHistory?.takeIf { it.timesCooked > 0 }?.let { CookedBadge(it) }

                    QuickActions(
                        hasVideo = !meal.youtube.isNullOrBlank(),
                        onPlan = { showAddToPlan = true },
                        onCooked = { showLogCooked = true },
                        onVideo = { openYoutube(uri = meal.youtube.orEmpty(), context = context, snackbar = snackbar) },
                    )

                    IngredientsSection(
                        meal = meal,
                        atHome = atHome,
                        gathered = gathered,
                        factor = factor,
                        servingsLabel = servingsLabel,
                        canDecrease = canDecrease,
                        canIncrease = canIncrease,
                        onDecrease = onDecrease,
                        onIncrease = onIncrease,
                        onToggle = { i -> gathered = if (i in gathered) gathered - i else gathered + i },
                        onAddMissing = { recipeInfoViewModel.addMissingToShoppingList(meal) }
                    )

                    StepsSection(
                        steps = texts.steps(meal.id, steps),
                        done = doneSteps,
                        onToggle = { i -> doneSteps = if (i in doneSteps) doneSteps - i else doneSteps + i }
                    )

                    meal.source?.takeIf { it.isNotBlank() }?.let { source ->
                        TextButton(onClick = { openUrl(uri = source, context = context, snackbar = snackbar) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.recipes_view_original))
                        }
                    }
                    TextButton(onClick = {
                        reportViewModel.open()
                        showReport = true
                    }) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.community_report))
                    }
                    meal.credit?.let { credit -> CreditSection(credit, isTranslated = !texts.isEnglish, onOpen = { openUrl(uri = it, context = context, snackbar = snackbar) }) }
                    Spacer(Modifier.height(8.dp))
                }
            }

            TopBar(
                title = texts.meal(meal.name),
                collapse = collapse,
                isFavorite = isFavorite,
                isSharing = isSharing,
                onBack = { navController.popBackStack() },
                onShare = share,
                onFavorite = {
                    mealsViewModel.findMealById(meal.id)?.let { mealsViewModel.toggleFavorite(it) }
                }
            )
        }
    }

    if (showReport) {
        val reportState by reportViewModel.state.collectAsState()
        ReportRecipeSheet(
            recipeName = texts.meal(meal.name),
            state = reportState,
            onDismiss = { showReport = false },
            onOpen = {
                showReport = false
                navController.navigate(it)
            },
            onSend = { reason, details ->
                reportViewModel.send(meal.id.orEmpty(), reason, details) {
                    showReport = false
                    snackbar.show(context.getString(R.string.community_report_sent))
                }
            }
        )
    }
    if (showLogCooked) {
        val caloriesPerServing by remember(meal.id) { journalViewModel.caloriesPerServing(meal) }.collectAsState(initial = null)
        LogCookedDialog(
            mealName = texts.meal(meal.name),
            today = journalViewModel.today,
            onDismiss = { showLogCooked = false },
            caloriesPerServing = caloriesPerServing,
            onSave = { day, rating, note, servings, time ->
                journalViewModel.log(meal, day, rating, note, servings, time)
                showLogCooked = false
            }
        )
    }
    if (showAddToPlan) {
        AddToPlanDialog(
            mealName = texts.meal(meal.name),
            today = plannerViewModel.today,
            onDismiss = { showAddToPlan = false },
            onConfirm = { date, slot ->
                plannerViewModel.addMeal(date, slot, meal)
                showAddToPlan = false
            }
        )
    }
}

/* ---------------------------------------------------------------- Hero & top bar */

@Composable
private fun Hero(meal: MealDetail, height: Dp, scrollPx: Int, collapse: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(0.dp))
    ) {
        RecipePhoto(
            url = meal.image,
            title = meal.name,
            contentDescription = LocalRecipeTexts.current.meal(meal.name),
            large = true,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primaryContainer)
                // Parallax: the photo moves at half the scroll speed.
                .graphicsLayer { translationY = scrollPx * 0.5f }
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.3f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.8f)
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = SheetOverlap + 20.dp)
                // Gone before the top bar shows its own title, so the two never overlap.
                .graphicsLayer { alpha = (1f - collapse * 1.6f).coerceIn(0f, 1f) },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = LocalRecipeTexts.current.meal(meal.name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = if (isShortWindow()) 1 else 3,
                overflow = TextOverflow.Ellipsis
            )
            val area = meal.area?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
            val category = meal.category?.takeIf { it.isNotBlank() }
            val author = meal.credit?.author?.takeIf { it.isNotBlank() }
            if (area != null || category != null || author != null) {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    author?.let { HeroTag(Icons.Rounded.Person, stringResource(R.string.community_by, it)) }
                    area?.let { HeroTag(Icons.Rounded.Place, LocalRecipeTexts.current.area(it)) }
                    category?.let { HeroTag(Icons.Rounded.RestaurantMenu, LocalRecipeTexts.current.category(it)) }
                }
            }
        }
    }
}

/** The cuisine or category on the photo: opaque, so it reads on bright and busy photos alike. */
@Composable
private fun HeroTag(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun TopBar(
    title: String,
    collapse: Float,
    isFavorite: Boolean,
    isSharing: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onFavorite: () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    val titleAlpha = ((collapse - 0.75f) / 0.25f).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(surface.copy(alpha = collapse))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.recipes_back), collapse, onClick = onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .alpha(titleAlpha)
        )
        RoundIconButton(Icons.Rounded.Share, stringResource(R.string.recipes_share_recipe), collapse, enabled = !isSharing, onClick = onShare)
        Spacer(Modifier.width(8.dp))

        // A little pop when the recipe is saved.
        val pop = remember { Animatable(1f) }
        var first by remember { mutableStateOf(true) }
        LaunchedEffect(isFavorite) {
            if (first) {
                first = false
                return@LaunchedEffect
            }
            if (isFavorite) {
                pop.snapTo(0.6f)
                pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
            }
        }
        RoundIconButton(
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            description = stringResource(if (isFavorite) R.string.recipes_remove_saved else R.string.recipes_save_recipe),
            collapse = collapse,
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else null,
            modifier = Modifier.scale(pop.value),
            onClick = onFavorite
        )
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    description: String,
    collapse: Float,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(lerp(Color.Black.copy(alpha = 0.35f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), collapse))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint ?: lerp(Color.White, onSurface, collapse),
            modifier = Modifier
                .size(22.dp)
                .alpha(if (enabled) 1f else 0.5f)
        )
    }
}

/* ---------------------------------------------------------------- Facts and nutrients */

@Composable
private fun FactsStrip(info: RecipeInfo) {
    val time = RecipeTimeDisplay.of(info.totalMinutes, info.prepMinutes, info.cookMinutes)
    val facts = listOfNotNull(
        time?.let {
            Triple(
                R.drawable.food_icon_clock,
                formatMinutes(it.minutes),
                stringResource(if (it.kind == RecipeTimeDisplay.Kind.HANDS_ON) R.string.recipes_stat_hands_on else R.string.recipes_stat_total)
            )
        },
        recipeLevelRes(info.difficulty)?.let { Triple(R.drawable.food_icon_level, stringResource(it), stringResource(R.string.recipes_stat_level)) },
        info.caloriesPerServing?.let { Triple(R.drawable.food_icon_flame, "$it", stringResource(R.string.recipes_stat_kcal_serving)) },
    )
    if (facts.isEmpty()) return
    KitchenCard {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp)) {
            facts.forEach { (icon, value, label) -> Fact(icon, value, label, Modifier.weight(1f)) }
        }
        Nutrients(info)
        val note = when (val n = time?.note) {
            is RecipeTimeDisplay.Note.IncludesResting -> stringResource(R.string.recipes_time_note_resting, formatMinutes(n.totalMinutes))
            RecipeTimeDisplay.Note.MostlyWaiting -> stringResource(R.string.recipes_time_note_waiting)
            null -> null
        }
        CardDivider()
        Text(
            text = listOfNotNull(stringResource(R.string.recipes_estimates), note).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

/** Protein, carbs and fat of a serving with their part of its energy, then fibre and sugar. */
@Composable
private fun Nutrients(info: RecipeInfo) {
    val nutrition = Nutrition(protein = info.protein ?: return, carbs = info.carbs ?: return, fat = info.fat ?: return)
    val colors = MaterialTheme.colorScheme
    val main = listOf(
        Triple(R.string.kitchen_meal_protein, nutrition.protein, colors.primary),
        Triple(R.string.kitchen_meal_carbs, nutrition.carbs, colors.tertiary),
        Triple(R.string.kitchen_meal_fat, nutrition.fat, colors.secondary),
    )
    CardDivider()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.nutrition_per_serving), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        nutrition.energyShares()?.let { shares ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                shares.toList().forEachIndexed { i, share ->
                    if (share > 0f) Box(Modifier.weight(share).fillMaxHeight().background(main[i].third))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            main.forEach { (label, grams, color) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(stringResource(R.string.kitchen_meal_grams, grams.roundToInt()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        val fibre = info.fibre
        val sugar = info.sugar
        if (fibre != null && sugar != null) Text(
            stringResource(R.string.kitchen_meal_fibre_sugar, fibre.roundToInt(), sugar.roundToInt()),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun Fact(@DrawableRes icon: Int, value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        FoodIcon(icon, size = 24.dp)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ---------------------------------------------------------------- Diet, history, actions */

@Composable
private fun DietBanner(check: DietCheck?, profile: DietProfile) {
    if (check == null || !profile.isActive) return
    val ok = check.isCompatible
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (ok) kitchenCardColor
                else MaterialTheme.colorScheme.errorContainer
            )
            .then(if (ok) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), MaterialTheme.shapes.medium) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = stringResource(if (ok) R.string.recipes_fits_diet else R.string.recipes_not_fit_diet),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = if (ok) profile.summaryText()
                else check.conflicts.entries.map { (flag, items) ->
                    stringResource(R.string.recipes_diet_conflict, stringResource(flag.labelRes), items.map { LocalRecipeTexts.current.ingredient(it) }.joinToString(", "))
                }.joinToString("\n"),
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun CookedBadge(history: RecipeCookHistory) {
    val last = remember(history.lastCookedOn) {
        history.lastCookedOn?.let {
            runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) }.getOrDefault(it)
        }
    }
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(kitchenCardColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FoodIcon(R.drawable.food_icon_pot, size = 20.dp)
        Text(
            text = pluralStringResource(R.plurals.recipes_cooked_times, history.timesCooked, history.timesCooked).let { times ->
                if (last != null) stringResource(R.string.recipes_cooked_last, times, last) else times
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false)
        )
        history.averageRating?.let {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
            Text("%.1f".format(it), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun QuickActions(hasVideo: Boolean, onPlan: () -> Unit, onCooked: () -> Unit, onVideo: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        ActionTile(icon = R.drawable.food_icon_calendar, label = stringResource(R.string.recipes_plan_it), onClick = onPlan)
        ActionTile(icon = R.drawable.food_icon_cooked, label = stringResource(R.string.recipes_cooked_short), onClick = onCooked)
        if (hasVideo) ActionTile(icon = R.drawable.food_icon_video, label = stringResource(R.string.recipes_video), onClick = onVideo)
    }
}

/* ---------------------------------------------------------------- Ingredients */

/** Names the recipe's and photo's authors and licences, each opening its page. */
@Composable
private fun CreditSection(credit: RecipeCredit, isTranslated: Boolean, onOpen: (String) -> Unit) {
    Column {
        if (credit.author != null) CreditLine(stringResource(R.string.community_credit, credit.author), null, onOpen)
        else credit.recipeLine?.let { CreditLine(stringResource(R.string.recipes_credit_recipe, it), credit.licenseUrl, onOpen) }
        credit.photoLine?.let { CreditLine(stringResource(R.string.recipes_credit_photo, it), credit.photoPage, onOpen) }
        if (!credit.changes.isNullOrBlank()) CreditLine(stringResource(R.string.recipes_credit_changes), null, onOpen)
        if (isTranslated && credit.recipeLine != null) CreditLine(stringResource(R.string.recipes_credit_translated), null, onOpen)
    }
}

@Composable
private fun CreditLine(text: String, url: String?, onOpen: (String) -> Unit) {
    val link = url?.takeIf { it.isNotBlank() }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = if (link != null) TextDecoration.Underline else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (link != null) Modifier.clickable(role = Role.Button) { onOpen(link) }.heightIn(min = 48.dp) else Modifier)
            .wrapContentHeight()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun SectionHeader(@DrawableRes icon: Int, title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodIcon(icon, size = 26.dp)
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Servings when the recipe's yield is known, otherwise a batch multiplier. */
private val MULTIPLIERS = listOf(0.5, 1.0, 1.5, 2.0, 3.0, 4.0)

@Composable
private fun ServingsStepper(label: String, canDecrease: Boolean, canIncrease: Boolean, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepperButton(Icons.Rounded.Remove, stringResource(R.string.recipes_fewer_servings), canDecrease, onDecrease)
        AnimatedContent(targetState = label, label = "servings") { text ->
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        StepperButton(Icons.Rounded.Add, stringResource(R.string.recipes_more_servings), canIncrease, onIncrease)
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun IngredientsSection(
    meal: MealDetail,
    atHome: List<Boolean>,
    gathered: Set<Int>,
    factor: Double,
    servingsLabel: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onToggle: (Int) -> Unit,
    onAddMissing: () -> Unit,
) {
    val rows = meal.ingredients.withIndex().filter { it.value.isNotBlank() }
    if (rows.isEmpty()) return
    val haveCount = rows.count { atHome.getOrNull(it.index) == true }
    val missing = rows.size - haveCount

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(R.drawable.food_icon_basket, stringResource(R.string.recipes_ingredients)) {
            ServingsStepper(servingsLabel, canDecrease, canIncrease, onDecrease, onIncrease)
        }
        KitchenCard {
            if (atHome.isNotEmpty()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            missing == 0 -> stringResource(R.string.recipes_have_all_at_home)
                            haveCount == 0 -> pluralStringResource(R.plurals.recipes_none_in_pantry, rows.size, rows.size)
                            else -> stringResource(R.string.recipes_home_progress, haveCount, rows.size, missing)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val progress by animateFloatAsState(haveCount / rows.size.toFloat(), label = "pantryProgress")
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        drawStopIndicator = {}
                    )
                }
                CardDivider()
            }
            rows.forEachIndexed { position, (i, name) ->
                // Starts where the names do
                if (position > 0) CardDivider(Modifier.padding(start = 72.dp))
                IngredientRow(
                    name = name.trim(),
                    measure = MeasureScaler.scale(LocalRecipeTexts.current.measure(meal.measures.getOrNull(i)), factor),
                    atHome = atHome.getOrNull(i) == true,
                    checked = i in gathered,
                    onClick = { onToggle(i) }
                )
            }
            if (missing > 0 && atHome.isNotEmpty()) {
                CardDivider()
                TextButton(
                    onClick = onAddMissing,
                    shape = RectangleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(pluralStringResource(R.plurals.recipes_add_missing_button, missing, missing), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Text(
            stringResource(R.string.recipes_tap_to_tick),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun IngredientRow(name: String, measure: String, atHome: Boolean, checked: Boolean, onClick: () -> Unit) {
    val textColor by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
        label = "ingredientText"
    )
    val container by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else Color.Transparent,
        label = "ingredientRow"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(container)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerImage(
            model = ingredientImageUrl(name, IngredientImageSize.SMALL),
            fallback = ingredientPlaceholder(name),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(44.dp)
                .padding(2.dp)
                .alpha(if (checked) 0.5f else 1f)
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = LocalRecipeTexts.current.ingredient(name),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                textDecoration = if (checked) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (measure.isNotEmpty()) {
                    Text(
                        measure,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (checked) 0.6f else 1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (atHome) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
                        Text(stringResource(R.string.recipes_at_home), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1)
                    }
                }
            }
        }
        CheckCircle(checked)
    }
}

@Composable
private fun CheckCircle(checked: Boolean) {
    val fill by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "checkFill"
    )
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(visible = checked, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

/* ---------------------------------------------------------------- Steps */

@Composable
private fun StepsSection(steps: List<String>, done: Set<Int>, onToggle: (Int) -> Unit) {
    Column {
        SectionHeader(R.drawable.food_icon_steps, stringResource(R.string.recipes_method)) {
            if (steps.isNotEmpty()) {
                Text(
                    stringResource(R.string.recipes_steps_done, done.size, steps.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (steps.isEmpty()) {
            Text(
                stringResource(R.string.recipes_no_instructions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        val next = steps.indices.firstOrNull { it !in done }
        steps.forEachIndexed { i, step ->
            TimelineStep(
                number = i + 1,
                text = step,
                isDone = i in done,
                isNext = i == next,
                isLast = i == steps.lastIndex,
                onClick = { onToggle(i) }
            )
        }
        if (next == null) {
            Text(
                stringResource(R.string.recipes_all_done),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun TimelineStep(number: Int, text: String, isDone: Boolean, isNext: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val dotColor by animateColorAsState(
        when {
            isDone -> MaterialTheme.colorScheme.primary
            isNext -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "dot"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(34.dp)) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(dotColor),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.recipes_done), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        "$number",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isLast) {
                Box(
                    Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (isDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 16.dp)
                .clip(MaterialTheme.shapes.medium)
                .then(
                    if (isNext) Modifier
                        .background(kitchenCardColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                    else Modifier
                )
                .toggleable(value = isDone, role = Role.Checkbox, onValueChange = { onClick() })
                .padding(horizontal = if (isNext) 16.dp else 4.dp, vertical = if (isNext) 14.dp else 6.dp)
                .alpha(if (isDone) 0.5f else 1f)
        ) {
            if (isNext) {
                Text(
                    stringResource(R.string.recipes_up_next),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(text = text.trim(), style = MaterialTheme.typography.bodyLarge)
        }
    }
}


/* ---------------------------------------------------------------- Bottom bar */

@Composable
private fun BottomActionBar(canCook: Boolean, onStartCooking: () -> Unit, onAddToPlan: () -> Unit) {
    val short = isShortWindow()
    Surface(tonalElevation = 3.dp, shadowElevation = 12.dp, color = MaterialTheme.colorScheme.surface) {
        Box(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = if (short) 4.dp else 12.dp)
        ) {
            Button(
                onClick = if (canCook) onStartCooking else onAddToPlan,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (short) 44.dp else 56.dp)
            ) {
                FoodIcon(if (canCook) R.drawable.food_icon_pot else R.drawable.food_icon_calendar, tint = LocalContentColor.current)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(if (canCook) R.string.recipes_start_cooking else R.string.recipes_add_to_plan),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Minutes as "45 min", "2 h" or "1h 30", in the app language. */
@Composable
private fun formatMinutes(total: Int): String = when {
    total < 60 -> stringResource(R.string.recipes_time_min, total)
    total % 60 == 0 -> stringResource(R.string.recipes_time_h, total / 60)
    else -> stringResource(R.string.recipes_time_h_min_short, total / 60, total % 60)
}

