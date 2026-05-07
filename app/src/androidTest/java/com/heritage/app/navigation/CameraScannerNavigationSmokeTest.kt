package com.heritage.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.heritage.core.designsystem.HeritageTheme
import com.heritage.core.navigation.HeritageRoutes
import com.heritage.feature.scanner.ScannerResolvedTargetActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CameraScannerNavigationSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun cameraScannerResultCanOpenStory() {
        setSmokeNavHost()

        composeRule.onNodeWithTag(CameraToScannerTag).performClick()
        composeRule.onNodeWithText("Target resolved").assertIsDisplayed()
        composeRule.onNodeWithText("Open Story").performClick()

        composeRule.onNodeWithTag(StoryDestinationTag).assertIsDisplayed()
    }

    @Test
    fun cameraScannerResultCanOpenAr() {
        setSmokeNavHost()

        composeRule.onNodeWithTag(CameraToScannerTag).performClick()
        composeRule.onNodeWithText("Target resolved").assertIsDisplayed()
        composeRule.onNodeWithText("Open AR").performClick()

        composeRule.onNodeWithTag(ArDestinationTag).assertIsDisplayed()
    }

    private fun setSmokeNavHost() {
        composeRule.setContent {
            val navController = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            HeritageTheme {
                NavHost(
                    navController = navController,
                    startDestination = HeritageRoutes.CameraAr
                ) {
                    composable(HeritageRoutes.CameraAr) {
                        Button(
                            modifier = Modifier.testTag(CameraToScannerTag),
                            onClick = { navController.navigate(HeritageRoutes.Scanner) }
                        ) {
                            Text("Open full scanner")
                        }
                    }
                    composable(HeritageRoutes.Scanner) {
                        ScannerResolvedTargetActions(
                            targetId = TargetId,
                            targetName = "Alexander Nevsky Cathedral",
                            targetKind = "Building",
                            onOpenStory = { targetId -> navController.navigate(HeritageRoutes.story(targetId)) },
                            onOpenAr = { targetId -> navController.navigate(HeritageRoutes.arViewer(targetId)) },
                            onScanAnother = {}
                        )
                    }
                    composable(
                        route = HeritageRoutes.StoryPattern,
                        arguments = listOf(navArgument(HeritageRoutes.StoryTargetArg) { type = NavType.StringType })
                    ) {
                        Text("Story destination", modifier = Modifier.testTag(StoryDestinationTag))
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
                    ) {
                        Text("AR destination", modifier = Modifier.testTag(ArDestinationTag))
                    }
                }
            }
        }
    }

    private companion object {
        const val TargetId = "building_alexander_nevsky_cathedral"
        const val CameraToScannerTag = "camera_to_scanner"
        const val StoryDestinationTag = "story_destination"
        const val ArDestinationTag = "ar_destination"
    }
}
