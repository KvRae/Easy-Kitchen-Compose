package com.kvrae.easykitchen.presentation.scan

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kvrae.easykitchen.domain.model.ScanCandidate
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.presentation.ingrendient.IngredientState
import com.kvrae.easykitchen.presentation.ingrendient.IngredientViewModel
import com.kvrae.easykitchen.utils.INGREDIENT_IMAGE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import java.io.File

/** Take or pick a photo, let Gemini spot the foods, review, and add them to the pantry. */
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
    val scope = rememberCoroutineScope()
    var photoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    fun analyze(uri: Uri) {
        photoUri = uri
        val known = (ingredientState as? IngredientState.Success)?.ingredients?.mapNotNull { it.strIngredient }.orEmpty()
        scope.launch {
            val bytes = runCatching { withContext(Dispatchers.IO) { ScanImageLoader.loadJpeg(context, uri, source.maxImageSide) } }
            bytes.fold(
                onSuccess = { viewModel.analyze(it, source, known) },
                onFailure = { viewModel.onImageError(it.message ?: "Couldn't read that image.") }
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
        Toast.makeText(
            context,
            "Added ${added.count} item${if (added.count == 1) "" else "s"} to your pantry",
            Toast.LENGTH_SHORT
        ).show()
        cameraFile.delete()
        navController.popBackStack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = { Text(source.title(), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            val review = state as? ScanState.Review
            if (review != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { photoUri = null; viewModel.reset() },
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("Rescan") }
                    Button(
                        onClick = viewModel::addSelected,
                        enabled = review.selectedCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("Add ${review.selectedCount} to pantry") }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            photoUri?.takeIf { state !is ScanState.Idle }?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Scanned photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(if (state is ScanState.Review) 120.dp else 260.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            when (val s = state) {
                ScanState.Idle, is ScanState.Added -> ScanIntro(
                    source = source,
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
                    Text(s.message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (s.canRetry && photoUri != null) OutlinedButton(onClick = viewModel::retry) { Text("Try again") }
                        Button(onClick = { photoUri = null; viewModel.reset() }) { Text("New photo") }
                    }
                }
                is ScanState.Review -> ReviewList(candidates = s.candidates, onToggle = viewModel::toggle)
            }
        }
    }
}

private fun ScanSource.title() = when (this) {
    ScanSource.FRIDGE -> "Scan your fridge"
    ScanSource.RECEIPT -> "Scan a receipt"
}

private fun ScanSource.analyzingText() = when (this) {
    ScanSource.FRIDGE -> "Spotting ingredients…"
    ScanSource.RECEIPT -> "Reading your receipt…"
}

private fun ScanSource.introText() = when (this) {
    ScanSource.FRIDGE ->
        "Snap your open fridge, a shelf or your shopping on the counter. We'll list the foods we can see " +
            "so you can add them to your pantry in one go."
    ScanSource.RECEIPT ->
        "Back from the shops? Photograph your receipt, flat and in good light. We'll pick out the food " +
            "you bought, add it to your pantry and tick it off your shopping list."
}

@Composable
private fun ScanIntro(source: ScanSource, onCamera: () -> Unit, onGallery: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            if (source == ScanSource.RECEIPT) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            source.introText(),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onCamera,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Take a photo")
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
            Text("Choose from gallery")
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
                "The photo is shrunk and sent to Google Gemini to identify foods. It isn't saved by the app.",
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
            Text("Found ${candidates.size} item${if (candidates.size == 1) "" else "s"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Untick anything that's wrong.",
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
                AsyncImage(
                    model = "$INGREDIENT_IMAGE_URL${item.name}.png",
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
                    Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    val note = listOfNotNull(
                        "Already in your pantry".takeIf { item.alreadyInPantry },
                        "Not sure".takeIf { item.confidence == ScanConfidence.LOW },
                        "Seen as \"${item.detectedAs}\"".takeIf { !item.detectedAs.equals(item.name, ignoreCase = true) },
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
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}
