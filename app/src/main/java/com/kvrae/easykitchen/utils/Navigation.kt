package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.presentation.community.ShareRecipeScreen
import com.kvrae.easykitchen.presentation.community.SharedRecipesScreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import com.kvrae.easykitchen.presentation.nutrition.NutritionNeedsScreen
import com.kvrae.easykitchen.presentation.nutrition.NutritionScreen
import com.kvrae.easykitchen.presentation.miscellaneous.kit.AppSnackbarHost
import com.kvrae.easykitchen.presentation.meal_detail.ShortHeroHeight
import com.kvrae.easykitchen.presentation.meal_detail.HeroHeight
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.RecipePageSkeleton
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ProvideRecipeTexts
import android.util.Log
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import com.kvrae.easykitchen.BuildConfig
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.data.session.SessionManager
import com.kvrae.easykitchen.presentation.account.ConfirmEmailScreen
import com.kvrae.easykitchen.presentation.basket.BasketScreen
import com.kvrae.easykitchen.presentation.filtered_meals.FilteredMealsScreen
import com.kvrae.easykitchen.presentation.forget_password.ForgetPasswordScreen
import com.kvrae.easykitchen.presentation.login.LoginScreen
import com.kvrae.easykitchen.presentation.main.MainScreen
import com.kvrae.easykitchen.presentation.meal_detail.MealDetailsScreen
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.onboarding.OnboardingScreen
import com.kvrae.easykitchen.presentation.register.RegisterScreen
import com.kvrae.easykitchen.presentation.search.SearchScreen
import com.kvrae.easykitchen.presentation.splash.SplashScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel


// setting the navigation composable
@Composable
fun App() {
    val isNetworkOn = rememberNetworkConnectivity()
    ProvideRecipeTexts(isNetworkOn) { AppSnackbarHost { Navigation(isNetworkOn) } }
}

// App Navigation routes
const val SPLASH_SCREEN_ROUTE = "splash"
const val ONBOARDING_SCREEN_ROUTE = "onboarding"
const val LOGIN_SCREEN_ROUTE = "login"
const val REGISTER_SCREEN_ROUTE = "register"
const val CONFIRM_EMAIL_ROUTE = "confirm_email"
const val FORGET_PASS_SCREEN_ROUTE = "forget"
const val MAIN_SCREEN_ROUTE = "main"
const val MEAL_DETAILS_SCREEN_ROUTE = "details"
const val FILTERED_MEALS_ROUTE = "filtered_meals"
const val BASKET_ROUTE = "basket"
const val FOOD_SCAN_ROUTE = "food_scan"
const val SAVED_MEALS_ROUTE = "saved_meals"
const val SETTINGS_ROUTE = "settings"
const val MEAL_PLANNER_ROUTE = "meal_planner"
const val DIET_PROFILE_ROUTE = "diet_profile"
const val COOK_MODE_ROUTE = "cook"
const val NUTRITION_ROUTE = "nutrition"
const val NUTRITION_NEEDS_ROUTE = "nutrition_needs"
const val COOK_JOURNAL_ROUTE = "journal"
const val SHARED_RECIPES_ROUTE = "shared_recipes"
const val SHARE_RECIPE_ROUTE = "share_recipe"
const val ADD_INGREDIENTS_ROUTE = "add_ingredients"
// Main screen routes
const val MAIN_HOME_ROUTE = "Home"
const val MAIN_MEALS_ROUTE = "Recipes"
const val MAIN_PLAN_ROUTE = "Plan"
const val MAIN_PANTRY_ROUTE = "Pantry"
const val MAIN_CHAT_ROUTE = "Chef"


const val SEARCH_BAR_LAYOUT_ROUTE = "search"
// Forgetting password routes
const val EMAIL_FPS_ROUTE = "email"
const val OTP_FPS_ROUTE = "otp"
const val PASSWORD_FPS_ROUTE = "password"

// setting navigator class
sealed class Screen(
    val route: String,
) {
    data object SplashScreen : Screen(SPLASH_SCREEN_ROUTE)

    data object OnboardingScreen : Screen(ONBOARDING_SCREEN_ROUTE)

    data object LoginScreen : Screen(LOGIN_SCREEN_ROUTE)

    data object RegisterScreen : Screen(REGISTER_SCREEN_ROUTE)

    data object ConfirmEmailScreen : Screen(CONFIRM_EMAIL_ROUTE)

    data object ForgetPassScreen : Screen(FORGET_PASS_SCREEN_ROUTE)

    data object MainScreen : Screen(MAIN_SCREEN_ROUTE)

    data object SearchLayout : Screen(SEARCH_BAR_LAYOUT_ROUTE)

    data object MealDetailsScreen : Screen(MEAL_DETAILS_SCREEN_ROUTE)

    data object FilteredMealsScreen : Screen(FILTERED_MEALS_ROUTE)

    data object BasketScreen : Screen(BASKET_ROUTE)

    data object FoodScanScreen : Screen(FOOD_SCAN_ROUTE)

    data object SavedMealsScreen : Screen(SAVED_MEALS_ROUTE)

    data object SettingsScreen : Screen(SETTINGS_ROUTE)

    data object MealPlannerScreen : Screen(MEAL_PLANNER_ROUTE)

    data object DietProfileScreen : Screen(DIET_PROFILE_ROUTE)

    data object NutritionScreen : Screen(NUTRITION_ROUTE)

    data object NutritionNeedsScreen : Screen(NUTRITION_NEEDS_ROUTE)

    data object CookModeScreen : Screen(COOK_MODE_ROUTE)

    data object CookJournalScreen : Screen(COOK_JOURNAL_ROUTE)

    data object SharedRecipesScreen : Screen(SHARED_RECIPES_ROUTE)

    data object ShareRecipeScreen : Screen(SHARE_RECIPE_ROUTE)

    data object AddIngredientsScreen : Screen(ADD_INGREDIENTS_ROUTE)
}

// setting the navigation composable
@Composable
fun Navigation(isNetworkOn: Boolean) {
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val userPreferencesManager: UserPreferencesManager = koinInject()
    val sessionManager: SessionManager = koinInject()
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Signs out from anywhere (drawer or settings) and returns to the login screen.
    fun logout() {
        scope.launch {
            userPreferencesManager.clearUserData()
            // The server may need a minute to wake up, so don't wait for it
            sessionManager.end()?.let { launch { sessionManager.endOnServer(it) } }
            if (BuildConfig.GOOGLE_SIGN_IN) {
                // So Google asks which account to use next time. Signing out works without it.
                try {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                } catch (e: ClearCredentialException) {
                    Log.w("Navigation", "Couldn't clear the Google session: ${e.type}")
                }
            }
            navController.navigate(Screen.LoginScreen.route) {
                popUpTo(Screen.MainScreen.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = Screen.SplashScreen.route) {
        composable(Screen.SplashScreen.route) {
            SplashScreen(
                navController = navController,
            )
        }

        composable(Screen.OnboardingScreen.route) {
            OnboardingScreen(
                navController = navController,
            )
        }

        composable(Screen.ForgetPassScreen.route) {
            ForgetPasswordScreen(
                navController = navController,
            )
        }

        composable(Screen.ConfirmEmailScreen.route) {
            ConfirmEmailScreen(navController = navController)
        }

        composable(Screen.LoginScreen.route) {
            LoginScreen(
                navController = navController,
            )
        }

        composable(Screen.RegisterScreen.route) {
            RegisterScreen(
                navController = navController,
            )
        }
        composable(Screen.MainScreen.route) {
            MainScreen(
                navController = navController,
                isNetworkOn = isNetworkOn,
                onLogout = ::logout
            )
        }
        composable("${Screen.MealDetailsScreen.route}/{mealId}") { backStackEntry ->
            val mealId = backStackEntry.arguments?.getString("mealId")
            val meals by mealsViewModel.meals.collectAsState()

            val meal = remember(meals, mealId) { meals.firstOrNull { it.idResponse == mealId } }

            // The recipe may be new, or removed by the user who shared it
            var isGone by remember(mealId) { mutableStateOf(false) }
            LaunchedEffect(mealId, meal == null) {
                if (mealId != null && meal == null) {
                    mealsViewModel.load()
                    isGone = mealsViewModel.meals.value.isNotEmpty()
                }
            }

            when (meal) {
                null if mealId == null -> {
                    Text(stringResource(R.string.shell_meal_not_found))
                }
                null if isGone -> RecipeGone(onBack = { navController.popBackStack() })
                null -> {
                    RecipePageSkeleton(photoHeight = if (isShortWindow()) ShortHeroHeight else HeroHeight)
                }
                else -> {
                    MealDetailsScreen(
                        navController = navController,
                        meal = meal.asMealDetail(),
                    )
                }
            }
        }
        composable("${Screen.CookModeScreen.route}/{mealId}") { backStackEntry ->
            val mealId = backStackEntry.arguments?.getString("mealId")
            val meals by mealsViewModel.meals.collectAsState()
            LaunchedEffect(mealId, meals) {
                if (mealId != null && meals.isEmpty()) mealsViewModel.fetchMeals()
            }
            val meal = remember(meals, mealId) { meals.firstOrNull { it.idResponse == mealId } }
            if (meal == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                com.kvrae.easykitchen.presentation.cook.CookModeScreen(
                    navController = navController,
                    meal = meal.asMealDetail(),
                )
            }
        }
        composable(Screen.CookJournalScreen.route) {
            com.kvrae.easykitchen.presentation.journal.CookJournalScreen(navController = navController)
        }
        composable(Screen.SharedRecipesScreen.route) {
            SharedRecipesScreen(navController = navController)
        }
        composable(Screen.ShareRecipeScreen.route) {
            ShareRecipeScreen(navController = navController)
        }
        composable(Screen.SearchLayout.route) {
            SearchScreen(
                navController = navController
            )
        }
        composable("${Screen.FilteredMealsScreen.route}/{ingredients}") { backStackEntry ->
            val ingredientsString = backStackEntry.arguments?.getString("ingredients") ?: ""
            val ingredientsList = ingredientsString.split(",").filter { it.isNotBlank() }

            FilteredMealsScreen(
                navController = navController,
                selectedIngredientNames = ingredientsList
            )
        }
        composable("${Screen.FilteredMealsScreen.route}/category/{category}") { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString("category") ?: ""
            FilteredMealsScreen(
                navController = navController,
                selectedIngredientNames = emptyList(),
                categoryName = categoryName
            )
        }
        composable(Screen.BasketScreen.route) {
            BasketScreen(navController = navController)
        }
        composable(Screen.AddIngredientsScreen.route) {
            com.kvrae.easykitchen.presentation.ingrendient.AddIngredientsScreen(navController = navController)
        }
        composable(
            route = "${Screen.FoodScanScreen.route}?source={source}",
            arguments = listOf(androidx.navigation.navArgument("source") { defaultValue = "FRIDGE" })
        ) { backStackEntry ->
            val source = backStackEntry.arguments?.getString("source")
                ?.let { name -> com.kvrae.easykitchen.domain.model.ScanSource.entries.firstOrNull { it.name == name } }
                ?: com.kvrae.easykitchen.domain.model.ScanSource.FRIDGE
            com.kvrae.easykitchen.presentation.scan.FoodScanScreen(navController = navController, source = source)
        }
        composable(Screen.SavedMealsScreen.route) {
            com.kvrae.easykitchen.presentation.meals.SavedMealsScreen(navController = navController)
        }
        composable(Screen.DietProfileScreen.route) {
            com.kvrae.easykitchen.presentation.diet.DietProfileScreen(navController = navController)
        }
        composable(Screen.NutritionScreen.route) {
            NutritionScreen(navController = navController)
        }
        composable(Screen.NutritionNeedsScreen.route) {
            NutritionNeedsScreen(navController = navController)
        }
        composable(Screen.MealPlannerScreen.route) {
            com.kvrae.easykitchen.presentation.planner.MealPlannerScreen(navController = navController)
        }
        composable(Screen.SettingsScreen.route) {
            com.kvrae.easykitchen.presentation.settings.SettingsScreen(
                navController = navController,
                onLogout = ::logout
            )
        }
    }
}


/** For recipes that are saved, planned or in the journal, but not in the catalogue any more. */
@Composable
private fun RecipeGone(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(stringResource(R.string.community_recipe_gone), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Button(onClick = onBack) { Text(stringResource(R.string.recipes_back)) }
    }
}

fun NavController.popThenNavigateTo(
    navigateRoute: String,
    popRoute: String,
) {
    this.navigate(navigateRoute) {
        popUpTo(popRoute) {
            inclusive = true
        }
    }
}
