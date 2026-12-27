package com.kvrae.easykitchen.presentation.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.SharedRecipe
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.presentation.account.AccountFixButton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePhoto
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCardRow
import com.kvrae.easykitchen.utils.MEAL_DETAILS_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.SHARE_RECIPE_ROUTE
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun SharedRecipesScreen(navController: NavController) {
    val viewModel = koinViewModel<SharedRecipesViewModel>()
    val state by viewModel.state.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.follow() }

    fun correct(recipe: SharedRecipe) {
        scope.launch {
            if (viewModel.hasOtherDraft(recipe)) {
                snackbar.show(context.getString(R.string.community_replace_draft), context.getString(R.string.community_replace)) {
                    viewModel.correct(recipe)
                    navController.navigate(SHARE_RECIPE_ROUTE)
                }
            } else {
                viewModel.correct(recipe)
                navController.navigate(SHARE_RECIPE_ROUTE)
            }
        }
    }

    SharedRecipesContent(
        state = state,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onShare = { navController.navigate(SHARE_RECIPE_ROUTE) },
        onOpen = { navController.navigate("$MEAL_DETAILS_SCREEN_ROUTE/${it.id}") },
        onCorrect = ::correct,
        // Asked first, because it can't be undone: sharing again needs a new review
        onRemove = { recipe ->
            snackbar.show(context.getString(R.string.community_remove_question, recipe.name), context.getString(R.string.community_remove)) {
                val problem = viewModel.remove(recipe.id)
                snackbar.show(context.getString(problem?.textRes ?: R.string.community_removed))
            }
        },
        onBack = { navController.popBackStack() },
        onOpenRoute = { navController.navigate(it) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedRecipesContent(
    state: SharedRecipesState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit,
    onOpen: (SharedRecipe) -> Unit,
    onCorrect: (SharedRecipe) -> Unit,
    onRemove: (SharedRecipe) -> Unit,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.community_mine_title),
                subtitle = stringResource(R.string.community_mine_subtitle),
                onBack = onBack
            )
        },
        bottomBar = {
            Button(
                onClick = onShare,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(52.dp)
            ) { Text(stringResource(R.string.community_share_title)) }
        }
    ) { padding ->
        PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                SharedRecipesState.Loading -> Message {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    MessageText(stringResource(R.string.community_loading))
                }
                is SharedRecipesState.Error -> Message {
                    MessageText(stringResource(state.problem.textRes))
                    Spacer(Modifier.height(16.dp))
                    if (state.problem.accountProblem != null) AccountFixButton(state.problem.accountProblem, onOpenRoute)
                    else Button(onClick = onRetry) { Text(stringResource(R.string.kitchen_retry)) }
                }
                is SharedRecipesState.Success -> if (state.recipes.isEmpty()) {
                    Message {
                        FoodIcon(R.drawable.food_icon_share_recipe, size = 88.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.community_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        MessageText(stringResource(R.string.community_empty_body))
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                        itemsIndexed(state.recipes, key = { _, recipe -> recipe.id }) { index, recipe ->
                            SharedRecipeRow(
                                recipe = recipe,
                                onClick = when {
                                    recipe.isPublished -> ({ onOpen(recipe) })
                                    recipe.isRejected -> ({ onCorrect(recipe) })
                                    else -> null
                                },
                                onRemove = { onRemove(recipe) },
                                modifier = Modifier.kitchenCardRow(isFirst = index == 0, isLast = index == state.recipes.lastIndex)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedRecipeRow(recipe: SharedRecipe, onClick: (() -> Unit)?, onRemove: () -> Unit, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecipePhoto(
            url = recipe.image.ifBlank { null },
            title = recipe.name,
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(recipe.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val (status, color) = when {
                recipe.isPublished -> R.string.community_status_published to MaterialTheme.colorScheme.primary
                recipe.isRejected -> R.string.community_status_rejected to MaterialTheme.colorScheme.error
                recipe.isWaiting -> R.string.community_status_waiting to MaterialTheme.colorScheme.onSurfaceVariant
                else -> R.string.community_status_hidden to MaterialTheme.colorScheme.error
            }
            Text(stringResource(status), style = MaterialTheme.typography.bodyMedium, color = color)
            if (recipe.isRejected) {
                if (recipe.note.isNotBlank()) Text(recipe.note, style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.community_tap_to_correct),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.community_remove_named, recipe.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Message(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Pull to refresh only works on content that scrolls
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { content() }
}

@Composable
private fun MessageText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}
