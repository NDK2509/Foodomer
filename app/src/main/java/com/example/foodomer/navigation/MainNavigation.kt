package com.example.foodomer.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.foodomer.R
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.BottomBar
import com.example.foodomer.ui.components.core.BottomBarItemProps
import com.example.foodomer.ui.components.share.ImportFoodDialog
import com.example.foodomer.ui.screens.CreateCategoryScreen
import com.example.foodomer.ui.screens.CreateFoodScreen
import com.example.foodomer.ui.screens.FoodDetailsScreen
import com.example.foodomer.ui.screens.HomeScreen
import com.example.foodomer.ui.screens.MapScreen
import com.example.foodomer.ui.screens.QrScannerScreen
import com.example.foodomer.ui.screens.RandomHistoryScreen
import com.example.foodomer.ui.screens.RandomizerScreen
import com.example.foodomer.ui.screens.SettingsScreen
import com.example.foodomer.ui.screens.TournamentScreen
import com.example.foodomer.ui.screens.WelcomeScreen
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.viewmodels.ShareImportEvent
import com.example.foodomer.ui.viewmodels.ShareImportViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

val LocalBottomBarPadding = compositionLocalOf { 0.dp }

@Composable
fun MainNavigation(
    pendingShareUriFlow: StateFlow<String?> = remember { MutableStateFlow<String?>(null) },
    onConsumePendingShareUri: () -> Unit = {},
    shareImportViewModel: ShareImportViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val pendingShareUri by pendingShareUriFlow.collectAsState()
    val shareImportState by shareImportViewModel.uiState.collectAsState()
    val globalSnackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingShareUri) {
        val uri = pendingShareUri ?: return@LaunchedEffect
        shareImportViewModel.onUriDetected(uri)
        onConsumePendingShareUri()
    }

    LaunchedEffect(shareImportViewModel) {
        shareImportViewModel.events.collect { event ->
            when (event) {
                is ShareImportEvent.Imported -> {
                    val onScanner = navController.currentBackStackEntry?.destination?.route ==
                        Destinations.QrScanner.route
                    navController.navigate(
                        Destinations.FoodDetails.routeWithFilledParams(event.result.foodId.toInt())
                    ) {
                        if (onScanner) {
                            popUpTo(Destinations.QrScanner.route) { inclusive = true }
                        }
                        launchSingleTop = true
                    }
                    val catNote = if (event.result.createdNewCategory) {
                        " (created '${event.result.categoryName}')"
                    } else {
                        ""
                    }
                    globalSnackbarHostState.currentSnackbarData?.dismiss()
                    globalSnackbarHostState.showSnackbar("Imported '${event.result.foodName}'$catNote")
                }

                is ShareImportEvent.Error -> {
                    globalSnackbarHostState.currentSnackbarData?.dismiss()
                    globalSnackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val isBottomBarShown = when {
        currentRoute == null -> true
        currentRoute == Destinations.Welcome.route -> false
        currentRoute == Destinations.CreateCategory.route -> false
        currentRoute.startsWith(Destinations.CreateFood.route) -> false
        currentRoute == Destinations.FoodDetails.routeWithParams -> false
        currentRoute == Destinations.QrScanner.route -> false
        currentRoute.startsWith(Destinations.Map.route) -> false
        currentRoute == Destinations.Tournament.route -> false
        currentRoute == Destinations.Settings.route -> false
        else -> true
    }

    val bottomBarItems = listOf(
        BottomBarItemProps(
            activeIcon = painterResource(R.drawable.ic_nav_home_filled),
            inactiveIcon = painterResource(R.drawable.ic_nav_home_outlined),
            label = "Home",
            destination = Destinations.Home.route,
            contentDescription = "Home"
        ),
        BottomBarItemProps(
            activeIcon = painterResource(R.drawable.ic_nav_spin_filled),
            inactiveIcon = painterResource(R.drawable.ic_nav_spin_outlined),
            label = "Spin",
            destination = Destinations.Randomizer.route,
            contentDescription = "Randomizer"
        ),
        BottomBarItemProps(
            activeIcon = painterResource(R.drawable.ic_nav_history_filled),
            inactiveIcon = painterResource(R.drawable.ic_nav_history_outlined),
            label = "History",
            destination = Destinations.History.route,
            contentDescription = "History"
        )
    )

    Scaffold(
        bottomBar = {
            BottomBar(
                navController = navController,
                items = bottomBarItems,
                isShown = isBottomBarShown
            )
        },
        backgroundColor = MaterialTheme.colors.background
    ) { paddingValues ->
        val bottomPad = paddingValues.calculateBottomPadding()
        CompositionLocalProvider(
            LocalBottomBarPadding provides bottomPad
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Destinations.Home.route,
                    enterTransition = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 }
                    },
                    exitTransition = {
                        fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 10 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 8 }
                    },
                    popExitTransition = {
                        fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 8 }
                    }
                ) {
                    composable(Destinations.Welcome.route) {
                        WelcomeScreen(navController)
                    }
                    composable(Destinations.Home.route) {
                        HomeScreen(navController)
                    }
                    composable(Destinations.Randomizer.route) {
                        RandomizerScreen(navController)
                    }
                    composable(Destinations.CreateCategory.route) {
                        CreateCategoryScreen(navController)
                    }
                    composable(
                        route = Destinations.CreateFood.routeWithOptionalFoodId,
                        arguments = listOf(
                            navArgument(Destinations.CreateFood.ARG_FOOD_ID) {
                                type = NavType.IntType
                                defaultValue = -1
                            }
                        )
                    ) { backStackEntry ->
                        val rawId = backStackEntry.arguments?.getInt(Destinations.CreateFood.ARG_FOOD_ID) ?: -1
                        CreateFoodScreen(
                            navController = navController,
                            foodId = rawId.takeIf { it > 0 }
                        )
                    }
                    composable(
                        route = Destinations.FoodDetails.routeWithParams,
                        arguments = listOf(navArgument("id") { type = NavType.IntType })
                    ) { backStackEntry ->
                        val foodId = backStackEntry.arguments?.getInt("id") ?: -1
                        FoodDetailsScreen(navController = navController, foodId = foodId)
                    }
                    composable(Destinations.History.route) {
                        RandomHistoryScreen(navController)
                    }
                    composable(Destinations.QrScanner.route) {
                        QrScannerScreen(
                            navController = navController,
                            isImportDialogOpen = shareImportState.pendingPayload != null,
                            onValidUriScanned = shareImportViewModel::onUriDetected
                        )
                    }
                    composable(
                        route = Destinations.Map.routeWithOptionalFocusId,
                        arguments = listOf(
                            navArgument(Destinations.Map.ARG_FOCUS_FOOD_ID) {
                                type = NavType.IntType
                                defaultValue = -1
                            }
                        )
                    ) { backStackEntry ->
                        val rawFocusId = backStackEntry.arguments?.getInt(Destinations.Map.ARG_FOCUS_FOOD_ID) ?: -1
                        MapScreen(
                            navController = navController,
                            focusFoodId = rawFocusId.takeIf { it > 0 }
                        )
                    }
                    composable(Destinations.Tournament.route) {
                        TournamentScreen(navController)
                    }
                    composable(Destinations.Settings.route) {
                        SettingsScreen(navController)
                    }
                }

                SnackbarHost(
                    hostState = globalSnackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = DEFAULT_PADDING, vertical = 14.dp)
                        .padding(bottom = if (isBottomBarShown) bottomPad else 0.dp)
                )
            }
        }
    }

    ImportFoodDialog(
        payload = shareImportState.pendingPayload,
        isImporting = shareImportState.isImporting,
        onConfirm = shareImportViewModel::confirmImport,
        onDismiss = shareImportViewModel::dismissImportDialog
    )
}
