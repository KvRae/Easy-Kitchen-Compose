package com.kvrae.easykitchen.presentation.main

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import com.kvrae.easykitchen.presentation.miscellaneous.components.SideNavRail
import com.kvrae.easykitchen.presentation.miscellaneous.kit.tabsOnSide
import com.kvrae.easykitchen.utils.FOOD_SCAN_ROUTE
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.presentation.basket.BasketScreen
import com.kvrae.easykitchen.presentation.chat.ChatScreen
import com.kvrae.easykitchen.presentation.chat.ChatViewModel
import com.kvrae.easykitchen.presentation.home.HomeDashboard
import com.kvrae.easykitchen.presentation.home.HomeScreen
import com.kvrae.easykitchen.presentation.ingrendient.IngredientViewModel
import com.kvrae.easykitchen.presentation.meals.MealsScreen
import com.kvrae.easykitchen.presentation.miscellaneous.components.BottomNavBar
import com.kvrae.easykitchen.presentation.miscellaneous.components.ConnectivitySnackbar
import com.kvrae.easykitchen.presentation.miscellaneous.components.ModalDrawerSheetContent
import com.kvrae.easykitchen.presentation.miscellaneous.components.TopBar
import com.kvrae.easykitchen.presentation.planner.MealPlannerScreen
import com.kvrae.easykitchen.utils.MAIN_CHAT_ROUTE
import com.kvrae.easykitchen.utils.MAIN_HOME_ROUTE
import com.kvrae.easykitchen.utils.MAIN_MEALS_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PANTRY_ROUTE
import com.kvrae.easykitchen.utils.MAIN_PLAN_ROUTE
import com.kvrae.easykitchen.utils.Screen
import com.kvrae.easykitchen.utils.UserPreferencesManager
import com.kvrae.easykitchen.utils.getNavItemByName
import com.kvrae.easykitchen.utils.navItems
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate

/** Plan and Pantry draw their own header (they have screen-specific actions). */
private val TABS_WITH_OWN_HEADER = setOf(MAIN_PLAN_ROUTE, MAIN_PANTRY_ROUTE)

@Composable
fun MainScreen(
    navController: NavController,
    isNetworkOn: Boolean,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val userPreferencesManager = remember { UserPreferencesManager(context) }
    val username by userPreferencesManager.username.collectAsState(initial = "")
    val email by userPreferencesManager.email.collectAsState(initial = "")

    // Pantry badge: how many items should be used up soon.
    val ingredientViewModel = koinViewModel<IngredientViewModel>()
    val pantry by ingredientViewModel.basketItems.collectAsState()
    val useSoonCount = remember(pantry) { HomeDashboard.useSoon(pantry, LocalDate.now()).size }

    val chatViewModel = koinViewModel<ChatViewModel>()
    val messageLimitStatus by chatViewModel.messageLimitStatus.collectAsState()
    val isLimitReached = messageLimitStatus is MessageLimitStatus.LimitReached

    var navItem by rememberSaveable { mutableStateOf(MAIN_HOME_ROUTE) }
    // Older saved state may hold a tab that no longer exists.
    if (getNavItemByName(navItem) == null) navItem = MAIN_HOME_ROUTE
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Back from any tab goes Home first, like most apps, instead of leaving the app.
    BackHandler(enabled = navItem != MAIN_HOME_ROUTE && drawerState.isClosed) { navItem = MAIN_HOME_ROUTE }
    // Without this, Back leaves the app while the menu is open.
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    fun closeDrawerThen(action: () -> Unit) {
        scope.launch { drawerState.close() }
        action()
    }

    ModalNavigationDrawer(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            ) {
                ModalDrawerSheetContent(
                    username = username,
                    email = email,
                    onLogout = { closeDrawerThen(onLogout) },
                    onSavedClick = { closeDrawerThen { navController.navigate(Screen.SavedMealsScreen.route) } },
                    onScanFridgeClick = { closeDrawerThen { navController.navigate(FOOD_SCAN_ROUTE) } },
                    onScanMealClick = { closeDrawerThen { navController.navigate("$FOOD_SCAN_ROUTE?source=MEAL") } },
                    onScanReceiptClick = { closeDrawerThen { navController.navigate("$FOOD_SCAN_ROUTE?source=RECEIPT") } },
                    onJournalClick = { closeDrawerThen { navController.navigate(Screen.CookJournalScreen.route) } },
                    onNutritionClick = { closeDrawerThen { navController.navigate(Screen.NutritionScreen.route) } },
                    onSharedRecipesClick = { closeDrawerThen { navController.navigate(Screen.SharedRecipesScreen.route) } },
                    onDietProfileClick = { closeDrawerThen { navController.navigate(Screen.DietProfileScreen.route) } },
                    onSettingsClick = { closeDrawerThen { navController.navigate(Screen.SettingsScreen.route) } },
                )
            }
        },
    ) {
        MainScreenScaffold(
            isNetworkOn = isNetworkOn,
            navController = navController,
            selectedRoute = navItem,
            username = username,
            badges = mapOf(MAIN_PANTRY_ROUTE to useSoonCount),
            onResetChat = {
                val removed = chatViewModel.clearMessages()
                if (removed.isNotEmpty()) snackbar.show(context.getString(R.string.shell_chat_cleared), context.getString(R.string.recipes_undo)) {
                    chatViewModel.undoClear(removed)
                }
            },
            onNavItemChange = { navItem = it },
            onMenuClick = { scope.launch { drawerState.open() } },
            isLimitReached = isLimitReached
        )
    }
}

@Composable
fun MainScreenScaffold(
    modifier: Modifier = Modifier,
    isNetworkOn: Boolean,
    navController: NavController,
    selectedRoute: String,
    username: String = "",
    badges: Map<String, Int> = emptyMap(),
    onResetChat: (() -> Unit)? = null,
    onNavItemChange: (String) -> Unit,
    onMenuClick: () -> Unit,
    isLimitReached: Boolean = false
) {
    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val internetConnectionError = stringResource(id = R.string.no_internet_connection)
    // Bottom tabs would take a fifth of the height of a phone held sideways.
    val sideTabs = tabsOnSide()
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding()
    ) {
        if (sideTabs) SideNavRail(
            navItems = navItems,
            navItem = selectedRoute,
            badges = badges,
            onNavItemSelect = onNavItemChange,
        )
        Scaffold(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = {
                SnackbarHost(hostState = snackBarHostState) { data ->
                    ConnectivitySnackbar(data)
                }
            },
            topBar = {
                if (selectedRoute !in TABS_WITH_OWN_HEADER) {
                    val item = getNavItemByName(selectedRoute)
                    TopBar(
                        name = selectedRoute,
                        title = item?.let { stringResource(it.titleRes) },
                        description = item?.descriptionRes?.let { stringResource(it) },
                        onMenuClick = onMenuClick,
                        onSavedClick = { navController.navigate(Screen.SavedMealsScreen.route) },
                        onResetChat = onResetChat,
                        username = username,
                        isLimitReached = isLimitReached
                    )
                }
            },
            bottomBar = {
                if (!sideTabs) BottomNavBar(
                    navItems = navItems,
                    navItem = selectedRoute,
                    badges = badges,
                    onNavItemSelect = onNavItemChange,
                )
            },
            content = { paddingValues ->
                AnimatedContent(
                    targetState = selectedRoute,
                    transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
                    label = "tab",
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize(),
                ) { route ->
                    MainScreenNavigation(
                        modifier = Modifier.fillMaxSize(),
                        navItem = route,
                        navController = navController,
                        onOpenTab = onNavItemChange,
                    )
                }
                DisposableEffect(key1 = isNetworkOn) {
                    if (!isNetworkOn) {
                        scope.launch {
                            snackBarHostState.showSnackbar(
                                message = internetConnectionError,
                                duration = SnackbarDuration.Indefinite,
                            )
                        }
                    }
                    onDispose {
                        scope.launch { snackBarHostState.currentSnackbarData?.dismiss() }
                    }
                }
            },
        )
    }
}

@Composable
fun MainScreenNavigation(
    modifier: Modifier,
    navItem: String? = null,
    navController: NavController,
    onOpenTab: (String) -> Unit = {},
) {
    when (navItem) {
        MAIN_MEALS_ROUTE -> MealsScreen(modifier = modifier, navController = navController)
        MAIN_PLAN_ROUTE -> MealPlannerScreen(navController = navController, modifier = modifier, asTab = true)
        MAIN_PANTRY_ROUTE -> BasketScreen(navController = navController, modifier = modifier, asTab = true)
        MAIN_CHAT_ROUTE -> ChatScreen(onOpen = navController::navigate, modifier = modifier)
        else -> HomeScreen(modifier = modifier, navController = navController, onOpenTab = onOpenTab)
    }
}
