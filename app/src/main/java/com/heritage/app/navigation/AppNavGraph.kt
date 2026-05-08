package com.heritage.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.heritage.app.R
import com.heritage.core.navigation.HeritageRoutes
import com.heritage.feature.arviewer.ArViewerScreen
import com.heritage.feature.arviewer.InAppArScreen
import com.heritage.feature.home.AccountSettingsScreen
import com.heritage.feature.home.AiChatScreen
import com.heritage.feature.home.AppSettingsScreen
import com.heritage.feature.home.AuthScreen
import com.heritage.feature.home.CameraArScreen
import com.heritage.feature.home.GlobalSearchScreen
import com.heritage.feature.home.HomeScreen
import com.heritage.feature.home.InteractionHistoryScreen
import com.heritage.feature.home.NearbyMapScreen
import com.heritage.feature.home.PersonalInformationScreen
import com.heritage.feature.home.RegistrationScreen
import com.heritage.feature.home.SavedScreen
import com.heritage.feature.home.SecurityScreen
import com.heritage.feature.home.WorldLandmarksCatalogScreen
import com.heritage.feature.scanner.ScannerScreen
import com.heritage.feature.settings.DeviceReadinessScreen
import com.heritage.feature.story.StoryDetailScreen

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppNavGraph() {
    val navController = rememberNavController()
    val sessionViewModel: NavSessionViewModel = hiltViewModel()
    val accessMode by sessionViewModel.accessMode.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopBar = currentRoute !in setOf(
        HeritageRoutes.Auth,
        HeritageRoutes.Register,
        HeritageRoutes.Home,
        HeritageRoutes.AccountSettings,
        HeritageRoutes.GlobalSearch,
        HeritageRoutes.AiChat,
        HeritageRoutes.CameraAr,
        HeritageRoutes.ArViewerRoutePattern,
        HeritageRoutes.InAppArRoutePattern,
        HeritageRoutes.AppSettings,
        HeritageRoutes.InteractionHistory,
        HeritageRoutes.WorldLandmarks,
        HeritageRoutes.NearbyMap,
        HeritageRoutes.NearbyMapRoutePattern,
        HeritageRoutes.PersonalInformation,
        HeritageRoutes.Security,
        HeritageRoutes.Saved
    )

    LaunchedEffect(currentRoute, accessMode) {
        val route = currentRoute ?: return@LaunchedEffect
        if (!RouteAccessPolicy.canAccess(route, accessMode)) {
            navController.navigate(HeritageRoutes.Auth) {
                launchSingleTop = true
                popUpTo(HeritageRoutes.Auth) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            if (showTopBar) {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    navigationIcon = {
                        TextButton(onClick = { navController.popBackStack() }) {
                            Text(stringResource(R.string.nav_back))
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                navController.navigate(HeritageRoutes.Home) {
                                    launchSingleTop = true
                                    popUpTo(HeritageRoutes.Home) { inclusive = false }
                                }
                            }
                        ) { Text(stringResource(R.string.nav_home)) }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HeritageRoutes.Auth,
            modifier = androidx.compose.ui.Modifier.padding(innerPadding)
        ) {
            composable(HeritageRoutes.Auth) {
                AuthScreen(
                    onAuthenticated = {
                        if (navController.currentDestination?.route == HeritageRoutes.Auth) {
                            navController.navigate(HeritageRoutes.Home) {
                                launchSingleTop = true
                                popUpTo(HeritageRoutes.Auth) { inclusive = true }
                            }
                        }
                    },
                    onOpenRegistration = { navController.navigate(HeritageRoutes.Register) }
                )
            }
            composable(HeritageRoutes.Register) {
                RegistrationScreen(
                    onBackToSignIn = { navController.popBackStack() },
                    onRegistered = {
                        navController.navigate(HeritageRoutes.Home) {
                            launchSingleTop = true
                            popUpTo(HeritageRoutes.Auth) { inclusive = true }
                        }
                    }
                )
            }
            composable(HeritageRoutes.Home) {
                HomeScreen(
                    onOpenSearch = { navController.navigate(HeritageRoutes.GlobalSearch) },
                    onOpenAppSettings = { navController.navigate(HeritageRoutes.AppSettings) },
                    onOpenDeviceReadiness = { navController.navigate(HeritageRoutes.DeviceReadiness) },
                    onOpenCameraAr = { navController.navigate(HeritageRoutes.CameraAr) },
                    onOpenHistory = { navController.navigate(HeritageRoutes.InteractionHistory) },
                    onOpenAiChat = { navController.navigate(HeritageRoutes.AiChat) },
                    onOpenWorldLandmarks = { navController.navigate(HeritageRoutes.WorldLandmarks) },
                    onOpenNearbyMap = { selectedPlaceId ->
                        navController.navigate(HeritageRoutes.nearbyMap(selectedPlaceId))
                    },
                    onOpenGlobalSearch = { navController.navigate(HeritageRoutes.GlobalSearch) },
                    onOpenAccountSettings = { navController.navigate(HeritageRoutes.AccountSettings) }
                )
            }
            composable(HeritageRoutes.WorldLandmarks) {
                WorldLandmarksCatalogScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = HeritageRoutes.NearbyMapRoutePattern,
                arguments = listOf(
                    navArgument(HeritageRoutes.NearbyMapSelectedPlaceArg) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                NearbyMapScreen(
                    onBack = { navController.popBackStack() },
                    initialSelectedPlaceId = entry.arguments?.getString(HeritageRoutes.NearbyMapSelectedPlaceArg)
                )
            }
            composable(HeritageRoutes.AccountSettings) {
                AccountSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onHome = { navController.navigate(HeritageRoutes.Home) { launchSingleTop = true } },
                    onAiChat = { navController.navigate(HeritageRoutes.AiChat) { launchSingleTop = true } },
                    onCameraAr = { navController.navigate(HeritageRoutes.CameraAr) { launchSingleTop = true } },
                    onHistory = { navController.navigate(HeritageRoutes.InteractionHistory) { launchSingleTop = true } },
                    onLoggedOut = {
                        navController.navigate(HeritageRoutes.Auth) {
                            launchSingleTop = true
                            popUpTo(HeritageRoutes.Home) { inclusive = true }
                        }
                    },
                    onOpenPersonalInfo = { navController.navigate(HeritageRoutes.PersonalInformation) },
                    onOpenSecurity = { navController.navigate(HeritageRoutes.Security) },
                    onOpenSaved = { navController.navigate(HeritageRoutes.Saved) }
                )
            }
            composable(HeritageRoutes.PersonalInformation) {
                PersonalInformationScreen(onBack = { navController.popBackStack() })
            }
            composable(HeritageRoutes.Security) {
                SecurityScreen(onBack = { navController.popBackStack() })
            }
            composable(HeritageRoutes.Saved) {
                SavedScreen(onBack = { navController.popBackStack() })
            }
            composable(HeritageRoutes.GlobalSearch) {
                GlobalSearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenStory = { targetId -> navController.navigate(HeritageRoutes.story(targetId)) },
                    onOpenAr = { targetId -> navController.navigate(HeritageRoutes.arViewer(targetId)) },
                    onOpenCamera = { navController.navigate(HeritageRoutes.CameraAr) { launchSingleTop = true } },
                    onOpenChat = { navController.navigate(HeritageRoutes.AiChat) { launchSingleTop = true } },
                    onOpenHistory = { navController.navigate(HeritageRoutes.InteractionHistory) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(HeritageRoutes.AppSettings) { launchSingleTop = true } },
                    onOpenNearbyMap = { navController.navigate(HeritageRoutes.nearbyMap()) { launchSingleTop = true } },
                    onOpenSaved = { navController.navigate(HeritageRoutes.Saved) { launchSingleTop = true } }
                )
            }
            composable(HeritageRoutes.AiChat) {
                AiChatScreen(
                    onBack = { navController.popBackStack() },
                    onHome = { navController.navigate(HeritageRoutes.Home) { launchSingleTop = true } },
                    onCameraAr = { navController.navigate(HeritageRoutes.CameraAr) { launchSingleTop = true } },
                    onHistory = { navController.navigate(HeritageRoutes.InteractionHistory) { launchSingleTop = true } },
                    onAccount = { navController.navigate(HeritageRoutes.AccountSettings) { launchSingleTop = true } }
                )
            }
            composable(HeritageRoutes.CameraAr) {
                CameraArScreen(
                    onHome = { navController.navigate(HeritageRoutes.Home) { launchSingleTop = true } },
                    onAiChat = { navController.navigate(HeritageRoutes.AiChat) { launchSingleTop = true } },
                    onOpenArViewer = { targetId ->
                        navController.navigate(HeritageRoutes.arViewer(targetId)) { launchSingleTop = true }
                    },
                    onOpenInAppAr = { itemId ->
                        navController.navigate(HeritageRoutes.inAppAr(itemId)) { launchSingleTop = true }
                    },
                    onOpenStory = { targetId -> navController.navigate(HeritageRoutes.story(targetId)) },
                    onHistory = { navController.navigate(HeritageRoutes.InteractionHistory) { launchSingleTop = true } },
                    onAccount = { navController.navigate(HeritageRoutes.AccountSettings) { launchSingleTop = true } }
                )
            }
            composable(
                route = HeritageRoutes.InAppArRoutePattern,
                arguments = listOf(navArgument(HeritageRoutes.InAppArItemArg) { type = NavType.StringType })
            ) { entry ->
                InAppArScreen(
                    itemId = entry.arguments?.getString(HeritageRoutes.InAppArItemArg).orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(HeritageRoutes.InteractionHistory) {
                InteractionHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onHome = { navController.navigate(HeritageRoutes.Home) { launchSingleTop = true } },
                    onAiChat = { navController.navigate(HeritageRoutes.AiChat) { launchSingleTop = true } },
                    onCameraAr = { navController.navigate(HeritageRoutes.CameraAr) { launchSingleTop = true } },
                    onAccount = { navController.navigate(HeritageRoutes.AccountSettings) { launchSingleTop = true } },
                    onOpenSaved = { navController.navigate(HeritageRoutes.Saved) }
                )
            }
            composable(HeritageRoutes.AppSettings) {
                AppSettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenScanner = { navController.navigate(HeritageRoutes.Scanner) },
                    onOpenDeviceReadiness = { navController.navigate(HeritageRoutes.DeviceReadiness) }
                )
            }
            composable(HeritageRoutes.Scanner) {
                ScannerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenStory = { targetId -> navController.navigate(HeritageRoutes.story(targetId)) },
                    onOpenAr = { targetId -> navController.navigate(HeritageRoutes.arViewer(targetId)) }
                )
            }
            composable(
                route = HeritageRoutes.ArViewerRoutePattern,
                arguments = listOf(
                    navArgument(HeritageRoutes.ArViewerTargetArg) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                ArViewerScreen(
                    initialTargetId = entry.arguments?.getString(HeritageRoutes.ArViewerTargetArg),
                    onOpenDetail = { targetId ->
                        val storyRoute = HeritageRoutes.story(targetId)
                        navController.navigate(storyRoute)
                    }
                )
            }
            composable(HeritageRoutes.DeviceReadiness) {
                DeviceReadinessScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAr = { navController.navigate(HeritageRoutes.arViewer()) }
                )
            }
            composable(
                route = HeritageRoutes.StoryPattern,
                arguments = listOf(navArgument(HeritageRoutes.StoryTargetArg) { type = NavType.StringType })
            ) {
                StoryDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
