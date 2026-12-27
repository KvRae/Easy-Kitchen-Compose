package com.kvrae.easykitchen.presentation.scan

import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.presentation.community.openRecipeForm
import androidx.activity.compose.BackHandler
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalRecipeTexts
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ShimmerImage
import com.kvrae.easykitchen.domain.model.ScanCandidate
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.presentation.account.AccountFixButton
import com.kvrae.easykitchen.presentation.ingrendient.IngredientState
import com.kvrae.easykitchen.presentation.ingrendient.IngredientViewModel
import com.kvrae.easykitchen.domain.util.ingredientImageUrl
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ingredientPlaceholder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import java.io.File

/** Take or pick a photo, let the AI spot the foods, review, and add them to the pantry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodScanScreen(
    navController: NavController,
    source: ScanSource = ScanSource.FRIDGE,
) {
    val viewModel = koinViewModel<FoodScanViewModel>()
    // Shared single instance; its catalogue lets us store the app's own ingredient names.
    val ingredientViewModel = koinViewModel<IngredientViewModel>()
    val ingredientState by ingredientViewModel.ingredientsState.collectAsState()
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val scope = rememberCoroutineScope()
    val short = isShortWindow()
    val snackbar = LocalAppSnackbar.current
    val openForm = openRecipeForm(navController)
    val unnamed = stringResource(R.string.nutrition_scanned_meal)
    var photoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var dish by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.show(it.asString(context)) } }

    fun analyze(uri: Uri) {
        photoUri = uri
        val known = (ingredientState as? IngredientState.Success)?.ingredients?.mapNotNull { it.strIngredient }.orEmpty()
        scope.launch {
            val bytes = runCatching { withContext(Dispatchers.IO) { ScanImageLoader.loadJpeg(context, uri, source.maxImageSide) } }
            bytes.fold(
                onSuccess = { viewModel.analyze(it, source, known, language, unnamed, dish) },
                onFailure = { viewModel.onImageError(UiText.Res(R.string.kitchen_scan_image_error)) }
            )
        }
    }

    val cameraFile = remember { File(context.cacheDir, "scans/scan.jpg").apply { parentFile?.mkdirs() } }
    val cameraUri = remember {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cameraFile)
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) analyze(cameraUri)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::analyze)
    }

    LaunchedEffect(state) {
        val added = state as? ScanState.Added ?: return@LaunchedEffect
        snackbar.show(context.resources.getQuantityString(R.plurals.kitchen_scan_added, added.count, added.count))
        cameraFile.delete()
        navController.popBackStack()
    }

    // A scanned meal is already saved, so leaving in any way keeps it
    fun close() {
        if (state is ScanState.Meal) cameraFile.delete()
        navController.popBackStack()
    }
    BackHandler(enabled = state is ScanState.Meal, onBack = ::close)

    Scaffold(
        topBar = {
            ScreenHeader(
                title = source.title(),
                subtitle = stringResource(if (source == ScanSource.MEAL) R.string.kitchen_meal_subtitle else R.string.kitchen_scan_subtitle),
                onBack = ::close
            )
        },
        bottomBar = {
            if (state is ScanState.Meal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = if (short) 4.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoUri = null
                            dish = ""
                            viewModel.undoMeal()
                            snackbar.show(context.getString(R.string.nutrition_scan_undone))
                        },
                        modifier = Modifier.height(if (short) 44.dp else 52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.recipes_undo)) }
                    Button(
                        onClick = ::close,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (short) 44.dp else 52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.recipes_done)) }
                }
            }
            val review = state as? ScanState.Review
            if (review != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = if (short) 4.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { photoUri = null; viewModel.reset() },
                        modifier = Modifier.height(if (short) 44.dp else 52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.kitchen_scan_rescan)) }
                    Button(
                        onClick = viewModel::addSelected,
                        enabled = review.selectedCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (short) 44.dp else 52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.kitchen_scan_add_to_pantry, review.selectedCount)) }
                }
            }
        }
    ) { padding ->
        val photo: @Composable (Modifier) -> Unit = { photoModifier ->
            photoUri?.takeIf { state !is ScanState.Idle }?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = stringResource(R.string.kitchen_scan_photo),
                    contentScale = ContentScale.Crop,
                    modifier = photoModifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
        val content: @Composable () -> Unit = {
            when (val s = state) {
                ScanState.Idle, is ScanState.Added -> ScanIntro(
                    source = source,
                    dish = dish,
                    onDish = { dish = it },
                    onCamera = { takePicture.launch(cameraUri) },
                    onGallery = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                ScanState.Analyzing -> CenteredMessage {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(source.analyzingText(), style = MaterialTheme.typography.titleMedium)
                }
                is ScanState.Error -> CenteredMessage {
                    Text(s.message.asString(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))
                    AccountFixButton(s.problem, navController::navigate)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (s.canRetry && photoUri != null) OutlinedButton(onClick = viewModel::retry) { Text(stringResource(R.string.kitchen_try_again)) }
                        Button(onClick = { photoUri = null; viewModel.reset() }) { Text(stringResource(R.string.kitchen_scan_new_photo)) }
                    }
                }
                is ScanState.Meal -> MealNutritionContent(
                    state = s,
                    onPortion = viewModel::setPortion,
                    onTime = viewModel::setTime,
                    onToggleFood = viewModel::toggleFood,
                    onRename = viewModel::renameDish,
                    onCorrect = viewModel::correctDish,
                    onShare = { if (!s.isCorrecting) openForm(RecipeDraft.from(s.meal.dish, s.eatenFoods), viewModel.photo) }
                )
                is ScanState.Review -> ReviewList(candidates = s.candidates, onToggle = viewModel::toggle)
            }
        }
        val page = Modifier
            .padding(padding)
            .fillMaxSize()
        if (short) {
            // The photo goes beside the results, which need the height.
            Row(page) {
                photo(
                    Modifier
                        .padding(start = 16.dp, bottom = 8.dp)
                        .width(220.dp)
                        .fillMaxHeight()
                )
                Box(Modifier.weight(1f)) { content() }
            }
        } else {
            Column(page) {
                photo(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(if (state is ScanState.Review || state is ScanState.Meal) 120.dp else 260.dp)
                )
                content()
            }
        }
    }
}

@Composable
private fun ScanSource.title() = stringResource(
    when (this) {
        ScanSource.FRIDGE -> R.string.kitchen_scan_fridge
        ScanSource.RECEIPT -> R.string.kitchen_scan_receipt
        ScanSource.MEAL -> R.string.kitchen_meal_title
    }
)

@Composable
private fun ScanSource.analyzingText() = stringResource(
    when (this) {
        ScanSource.FRIDGE -> R.string.kitchen_scan_analyzing_fridge
        ScanSource.RECEIPT -> R.string.kitchen_scan_analyzing_receipt
        ScanSource.MEAL -> R.string.kitchen_meal_analyzing
    }
)

@Composable
private fun ScanSource.introText() = stringResource(
    when (this) {
        ScanSource.FRIDGE -> R.string.kitchen_scan_intro_fridge
        ScanSource.RECEIPT -> R.string.kitchen_scan_intro_receipt
        ScanSource.MEAL -> R.string.kitchen_meal_intro
    }
)

@Composable
private fun ScanIntro(source: ScanSource, dish: String, onDish: (String) -> Unit, onCamera: () -> Unit, onGallery: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = if (isShortWindow()) 8.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FoodIcon(
            when (source) {
                ScanSource.RECEIPT -> R.drawable.food_icon_scan_receipt
                ScanSource.MEAL -> R.drawable.food_icon_scan_meal
                ScanSource.FRIDGE -> R.drawable.food_icon_scan_fridge
            },
            size = if (isShortWindow()) 48.dp else 88.dp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            source.introText(),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(if (isShortWindow()) 16.dp else 32.dp))
        if (source == ScanSource.MEAL) {
            DishField(dish, onDish, stringResource(R.string.kitchen_meal_dish_optional))
            Spacer(Modifier.height(16.dp))
        }
        Button(
            onClick = onCamera,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.kitchen_scan_take_photo))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onGallery,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.kitchen_scan_choose_gallery))
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.kitchen_scan_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReviewList(candidates: List<ScanCandidate>, onToggle: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Text(pluralStringResource(R.plurals.kitchen_scan_found, candidates.size, candidates.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.kitchen_scan_untick),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
        items(candidates, key = { it.name }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !item.alreadyInPantry) { onToggle(item.name) }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.selected || item.alreadyInPantry,
                    enabled = !item.alreadyInPantry,
                    onCheckedChange = { onToggle(item.name) }
                )
                ShimmerImage(
                    model = ingredientImageUrl(item.name),
                    fallback = ingredientPlaceholder(item.name),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .padding(4.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(LocalRecipeTexts.current.ingredient(item.name), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    val inPantry = stringResource(R.string.kitchen_shopping_in_pantry)
                    val notSure = stringResource(R.string.kitchen_scan_not_sure)
                    val seenAs = stringResource(R.string.kitchen_scan_seen_as, item.detectedAs)
                    val note = listOfNotNull(
                        inPantry.takeIf { item.alreadyInPantry },
                        notSure.takeIf { item.confidence == ScanConfidence.LOW },
                        seenAs.takeIf { !item.detectedAs.equals(item.name, ignoreCase = true) },
                    ).joinToString(" · ")
                    if (note.isNotEmpty()) {
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isShortWindow()) 16.dp else 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}
