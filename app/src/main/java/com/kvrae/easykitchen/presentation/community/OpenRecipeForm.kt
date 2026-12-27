package com.kvrae.easykitchen.presentation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.domain.usecases.StartRecipeDraftUseCase
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import com.kvrae.easykitchen.utils.SHARE_RECIPE_ROUTE
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Opens the form for sharing with a recipe already in it. Asks first when another one is being written. */
@Composable
fun openRecipeForm(navController: NavController): (draft: RecipeDraft, photo: ByteArray?) -> Unit {
    val start = koinInject<StartRecipeDraftUseCase>()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun open() = navController.navigate(SHARE_RECIPE_ROUTE) { launchSingleTop = true }
    return { draft, photo ->
        scope.launch {
            if (start(draft, photo)) open()
            else snackbar.show(context.getString(R.string.community_replace_draft), context.getString(R.string.community_replace)) {
                start(draft, photo, replace = true)
                open()
            }
        }
    }
}
