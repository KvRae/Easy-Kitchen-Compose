package com.kvrae.easykitchen.presentation.ingrendient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.navigation.NavController
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import org.koin.androidx.compose.koinViewModel

/** The ingredient picker, opened from the Pantry tab's Add button. */
@Composable
fun AddIngredientsScreen(navController: NavController) {
    val viewModel = koinViewModel<IngredientViewModel>()
    val count by viewModel.basketCount.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding()
    ) {
        ScreenHeader(
            title = stringResource(R.string.kitchen_pantry_add_ingredients),
            subtitle = stringResource(R.string.kitchen_ingredients_subtitle),
            onBack = { navController.popBackStack() },
        ) {
            HeaderAction(Icons.Rounded.Kitchen, contentDescription = stringResource(R.string.kitchen_ingredients_back_to_pantry), badge = count, onClick = { navController.popBackStack() })
        }
        IngredientsScreen(modifier = Modifier.weight(1f), navController = navController)
    }
}
