package com.kvrae.easykitchen.presentation.community

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kvrae.easykitchen.presentation.scan.ScanImageLoader
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.utils.UiText
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.IngredientLine
import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.domain.model.StepLine
import com.kvrae.easykitchen.presentation.account.AccountFixButton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.utils.SHARED_RECIPES_ROUTE
import com.kvrae.easykitchen.utils.SHARE_RECIPE_ROUTE
import org.koin.androidx.compose.koinViewModel

@Composable
fun ShareRecipeScreen(navController: NavController) {
    val viewModel = koinViewModel<ShareRecipeViewModel>()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val language = LocalConfiguration.current.locales[0].language

    LaunchedEffect(Unit) {
        viewModel.sent.collect {
            snackbar.show(context.getString(R.string.community_sent))
            navController.navigate(SHARED_RECIPES_ROUTE) {
                // Either opened from that list, or in place of the form
                popUpTo(SHARE_RECIPE_ROUTE) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.filled.collect { before ->
            snackbar.show(context.getString(R.string.community_filled), context.getString(R.string.recipes_undo)) { viewModel.undoFill(before) }
        }
    }
    LaunchedEffect(Unit) { viewModel.photoErrors.collect { snackbar.show(context.getString(R.string.kitchen_scan_image_error)) } }
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberPhotoPicker { uri, done ->
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { ScanImageLoader.loadJpeg(context, uri) } }
                .fold(viewModel::addPhoto) { viewModel.photoFailed() }
            done()
        }
    }
    DisposableEffect(Unit) { onDispose(viewModel::keepNow) }

    ShareRecipeContent(
        draft = viewModel.draft,
        publicName = viewModel.publicName,
        showMissing = viewModel.showMissing,
        isSending = viewModel.isSending,
        problem = viewModel.problem,
        fill = FillState(viewModel.isFilling, viewModel.fillError, viewModel.fillProblem),
        onFill = { viewModel.fill(language) },
        photo = PhotoActions(pickPhoto.camera, pickPhoto.gallery, viewModel::removePhoto),
        onEdit = viewModel::edit,
        onSend = viewModel::ask,
        onBack = { navController.popBackStack() },
        onOpen = { navController.navigate(it) },
    )
    if (viewModel.isAsking) {
        ShareConsentDialog(viewModel.publicName, viewModel.draft?.photo != null, onDismiss = viewModel::cancel, onConfirm = { viewModel.confirm(language) })
    }
}

/** Making a recipe public is asked every time, because others may see it before it can be removed. */
@Composable
internal fun ShareConsentDialog(publicName: String, hasPhoto: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.community_consent_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (publicName.isBlank()) stringResource(R.string.community_consent_body_no_name)
                    else stringResource(R.string.community_consent_body, publicName)
                )
                if (hasPhoto) Text(stringResource(R.string.community_consent_photo))
            }
        },
        confirmButton = { Button(onClick = onConfirm) { Text(stringResource(R.string.community_consent_yes)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.community_consent_no)) } }
    )
}

/** The AI completing the recipe: running, or why it couldn't. */
internal data class FillState(val isFilling: Boolean = false, val error: UiText? = null, val problem: AiProblem? = null)

@Composable
internal fun ShareRecipeContent(
    draft: RecipeDraft?,
    publicName: String,
    showMissing: Boolean,
    isSending: Boolean,
    problem: CommunityProblem?,
    fill: FillState,
    onFill: () -> Unit,
    photo: PhotoActions,
    onEdit: ((RecipeDraft) -> RecipeDraft) -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
    onOpen: (route: String) -> Unit,
) {
    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.community_share_title),
                subtitle = stringResource(R.string.community_share_subtitle),
                onBack = onBack
            )
        },
        bottomBar = {
            if (draft != null) SendBar(draft, showMissing, isSending, fill.isFilling, problem, onSend, onOpen)
        }
    ) { padding ->
        // Read from the phone in a moment
        if (draft == null) return@Scaffold
        val canEdit = !isSending && !fill.isFilling
        val missing = if (showMissing) draft.missing else emptySet()
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "about") { AboutSharing(publicName) }
            item(key = "name") {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { text -> onEdit { it.copy(name = text.take(RecipeDraft.MAX_NAME)) } },
                    label = { Text(stringResource(R.string.community_name)) },
                    singleLine = true,
                    enabled = canEdit,
                    isError = RecipeDraft.Missing.NAME in missing,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "photo") { PhotoCard(draft.photo, canEdit, photo) }
            item(key = "fill") { FillCard(draft.canFill && !isSending, fill, onFill, onOpen) }
            item(key = "numbers") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(draft.servings, stringResource(R.string.community_servings), RecipeDraft.MAX_SERVINGS, canEdit, Modifier.weight(1f)) { text ->
                        onEdit { it.copy(servings = text) }
                    }
                    NumberField(draft.minutes, stringResource(R.string.community_minutes), RecipeDraft.MAX_MINUTES, canEdit, Modifier.weight(1f)) { text ->
                        onEdit { it.copy(minutes = text) }
                    }
                }
            }

            item(key = "ingredients") { FormTitle(R.drawable.food_icon_basket, stringResource(R.string.community_ingredients)) }
            items(draft.ingredients, key = { "ingredient_${it.id}" }) { line ->
                IngredientFields(
                    line = line,
                    enabled = canEdit,
                    isError = RecipeDraft.Missing.INGREDIENTS in missing && line.name.isBlank(),
                    onChange = { changed -> onEdit { it.withIngredient(changed) } },
                    onRemove = { onEdit { it.removeIngredient(line.id) } }.takeIf { draft.ingredients.size > 1 }
                )
            }
            if (draft.canAddIngredient) {
                item(key = "add_ingredient") { AddButton(stringResource(R.string.community_add_ingredient)) { onEdit { it.addIngredient() } } }
            }

            item(key = "steps") { FormTitle(R.drawable.food_icon_steps, stringResource(R.string.community_steps)) }
            itemsIndexed(draft.steps, key = { _, step -> "step_${step.id}" }) { index, step ->
                StepField(
                    number = index + 1,
                    step = step,
                    enabled = canEdit,
                    isError = RecipeDraft.Missing.STEPS in missing,
                    onChange = { changed -> onEdit { it.withStep(changed) } },
                    onRemove = { onEdit { it.removeStep(step.id) } }.takeIf { draft.steps.size > 1 }
                )
            }
            if (draft.canAddStep) {
                item(key = "add_step") { AddButton(stringResource(R.string.community_add_step)) { onEdit { it.addStep() } } }
            }
        }
    }
}

/** What happens with the recipe and what others will see, before anything is sent. */
@Composable
private fun AboutSharing(publicName: String) {
    KitchenCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.community_about_review), style = MaterialTheme.typography.bodyMedium)
            if (publicName.isNotBlank()) {
                Text(
                    stringResource(R.string.community_about_name, publicName),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                stringResource(R.string.community_about_rules),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal class PhotoActions(val onCamera: () -> Unit, val onGallery: () -> Unit, val onRemove: () -> Unit)

/** The user's own photo, which others will see. Without one a free photo is searched. */
@Composable
private fun PhotoCard(photo: String?, enabled: Boolean, actions: PhotoActions) {
    KitchenCard {
        if (photo != null) {
            AsyncImage(
                model = File(photo),
                contentDescription = stringResource(R.string.community_photo_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FoodIcon(R.drawable.food_icon_scan_meal, size = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.community_photo_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(if (photo == null) R.string.community_photo_hint else R.string.community_photo_public),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (photo != null) {
                    IconButton(onClick = actions.onRemove, enabled = enabled) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.community_photo_remove), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.onCamera, enabled = enabled) { Text(stringResource(R.string.kitchen_scan_take_photo)) }
                OutlinedButton(onClick = actions.onGallery, enabled = enabled) { Text(stringResource(R.string.kitchen_scan_choose_gallery)) }
            }
        }
    }
}

private class PhotoPicker(val camera: () -> Unit, val gallery: () -> Unit)

/** [onPhoto] calls `done` when it has read the photo, because the camera's copy is deleted then. */
@Composable
private fun rememberPhotoPicker(onPhoto: (uri: Uri, done: () -> Unit) -> Unit): PhotoPicker {
    val context = LocalContext.current
    val file = remember { File(context.cacheDir, "scans/recipe.jpg") }
    val uri = remember { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) onPhoto(uri) { file.delete() }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) onPhoto(picked) {}
    }
    return PhotoPicker(
        camera = {
            file.parentFile?.mkdirs()
            camera.launch(uri)
        },
        gallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    )
}

/** For quick sharing: the user gives the dish and the AI writes the rest, which the user can still change. */
@Composable
private fun FillCard(canFill: Boolean, state: FillState, onFill: () -> Unit, onOpen: (route: String) -> Unit) {
    KitchenCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FoodIcon(R.drawable.food_icon_chef, size = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.community_fill_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.community_fill_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.isFilling) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it.asString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            AccountFixButton(state.problem, onOpen, Modifier.fillMaxWidth())
            FilledTonalButton(onClick = onFill, enabled = canFill && !state.isFilling, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (state.isFilling) R.string.community_filling else R.string.community_fill))
            }
        }
    }
}

@Composable
private fun FormTitle(icon: Int, title: String) {
    Row(
        Modifier.padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FoodIcon(icon, size = 24.dp)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NumberField(value: String, label: String, max: Int, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(RecipeDraft.number(it, max)) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier
    )
}

@Composable
private fun IngredientFields(line: IngredientLine, enabled: Boolean, isError: Boolean, onChange: (IngredientLine) -> Unit, onRemove: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = line.name,
            onValueChange = { onChange(line.copy(name = it.take(RecipeDraft.MAX_INGREDIENT))) },
            label = { Text(stringResource(R.string.community_ingredient), maxLines = 1) },
            enabled = enabled,
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1.5f)
        )
        OutlinedTextField(
            value = line.measure,
            onValueChange = { onChange(line.copy(measure = it.take(RecipeDraft.MAX_MEASURE))) },
            label = { Text(stringResource(R.string.community_measure), maxLines = 1) },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f)
        )
        if (onRemove != null) RemoveButton(stringResource(R.string.community_remove_ingredient, line.name), onRemove)
    }
}

@Composable
private fun StepField(number: Int, step: StepLine, enabled: Boolean, isError: Boolean, onChange: (StepLine) -> Unit, onRemove: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = step.text,
            onValueChange = { onChange(step.copy(text = it.take(RecipeDraft.MAX_STEP))) },
            label = { Text(stringResource(R.string.community_step, number)) },
            enabled = enabled,
            isError = isError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.weight(1f)
        )
        if (onRemove != null) RemoveButton(stringResource(R.string.community_remove_step, number), onRemove)
    }
}

@Composable
private fun RemoveButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Rounded.Close, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, Modifier.padding(start = 8.dp))
    }
}

/** The button stays above the keyboard, with what stops the recipe from being sent. */
@Composable
private fun SendBar(
    draft: RecipeDraft,
    showMissing: Boolean,
    isSending: Boolean,
    isFilling: Boolean,
    problem: CommunityProblem?,
    onSend: () -> Unit,
    onOpen: (route: String) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val message = when {
                problem != null -> problem.textRes
                !showMissing -> null
                RecipeDraft.Missing.NAME in draft.missing -> R.string.community_missing_name
                RecipeDraft.Missing.INGREDIENTS in draft.missing -> R.string.community_missing_ingredients
                RecipeDraft.Missing.STEPS in draft.missing -> R.string.community_missing_steps
                else -> null
            }
            if (message != null) {
                Text(stringResource(message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            AccountFixButton(problem?.accountProblem, onOpen, Modifier.fillMaxWidth())
            Button(onClick = onSend, enabled = !isSending && !isFilling, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (isSending) {
                    Box(Modifier.padding(end = 12.dp)) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }
                }
                Text(stringResource(if (isSending) R.string.community_sending else R.string.community_send))
            }
        }
    }
}
