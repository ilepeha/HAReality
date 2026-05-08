package com.heritage.feature.arviewer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.AudioPlayerState
import com.heritage.core.model.BodyBlock
import com.heritage.core.model.BodyBlockType
import com.heritage.core.model.ReenactmentRuntimeState
import com.heritage.core.model.StoryScene
import com.heritage.core.model.StorySceneType
import com.heritage.feature.arviewer.ui.StoryOverlay
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StoryOverlayComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun actionsAreVisible() {
        composeRule.setContent {
            StoryOverlay(
                scene = StoryScene(
                    id = "scene",
                    targetId = "target",
                    sceneType = StorySceneType.painting_story_overlay,
                    title = "Title",
                    summary = "Summary",
                    bodyBlocks = listOf(BodyBlock(BodyBlockType.Paragraph, "text", null, null)),
                    audioGuideAssetId = "audio",
                    videoAssetIds = emptyList(),
                    actionIds = listOf("learn_more", "listen", "show_map"),
                    reenactmentConfigId = null,
                    estimatedDurationSeconds = 30
                ),
                actions = listOf(
                    AppAction("learn_more", AppActionKind.LearnMore, "Learn More", "detail"),
                    AppAction("listen", AppActionKind.Listen, "Listen", "audio"),
                    AppAction("show_map", AppActionKind.ShowMap, "Show Map", "map")
                ),
                audioPlayerState = AudioPlayerState(),
                reenactmentState = ReenactmentRuntimeState(),
                loading = false,
                pinnedToSpace = false,
                onAction = {},
                onDismiss = {},
                onReplay = {},
                onDismissReenactment = {}
            )
        }

        composeRule.onNodeWithTag("story_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Learn More").assertIsDisplayed()
        composeRule.onNodeWithText("Listen").assertIsDisplayed()
        composeRule.onNodeWithText("Show Map").assertIsDisplayed()
    }

    @Test
    fun dismissAndReplayButtonsInvokeCallbacks() {
        var dismissed = false
        var replayed = false
        composeRule.setContent {
            StoryOverlay(
                scene = StoryScene(
                    id = "scene",
                    targetId = "target",
                    sceneType = StorySceneType.painting_story_overlay,
                    title = "Title",
                    summary = "Summary",
                    bodyBlocks = listOf(BodyBlock(BodyBlockType.Paragraph, "text", null, null)),
                    audioGuideAssetId = "audio",
                    videoAssetIds = emptyList(),
                    actionIds = listOf("learn_more"),
                    reenactmentConfigId = null,
                    estimatedDurationSeconds = 30
                ),
                actions = listOf(
                    AppAction("learn_more", AppActionKind.LearnMore, "Learn More", "detail")
                ),
                audioPlayerState = AudioPlayerState(),
                reenactmentState = ReenactmentRuntimeState(),
                loading = false,
                pinnedToSpace = false,
                onAction = {},
                onDismiss = { dismissed = true },
                onReplay = { replayed = true },
                onDismissReenactment = {}
            )
        }

        composeRule.onNodeWithText("Dismiss").performClick()
        composeRule.onNodeWithText("Replay").performClick()

        composeRule.runOnIdle {
            assertTrue(dismissed)
            assertTrue(replayed)
        }
    }
}
