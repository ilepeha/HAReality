package com.heritage.feature.arviewer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.AudioPlayerState
import com.heritage.core.model.ReenactmentPlaybackState
import com.heritage.core.model.ReenactmentRuntimeState
import com.heritage.core.model.StoryScene

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryOverlay(
    scene: StoryScene,
    actions: List<AppAction>,
    audioPlayerState: AudioPlayerState,
    reenactmentState: ReenactmentRuntimeState,
    loading: Boolean,
    pinnedToSpace: Boolean,
    onAction: (AppAction) -> Unit,
    onDismiss: () -> Unit,
    onReplay: () -> Unit,
    onDismissReenactment: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hiddenMenuExpanded by remember(scene.id) { mutableStateOf(false) }
    val primaryActions = remember(actions) {
        actions.filter { action ->
            action.kind == AppActionKind.LearnMore || action.kind == AppActionKind.ShowMap
        }
    }
    val hiddenActions = remember(actions) {
        actions.filter { action ->
            action.kind != AppActionKind.LearnMore && action.kind != AppActionKind.ShowMap
        }
    }
    val visiblePrimaryActions = if (primaryActions.isEmpty()) actions else primaryActions

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("story_overlay"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scene.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }

            scene.bodyBlocks.firstOrNull()?.let { block ->
                Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (audioPlayerState.isPlaying) {
                Text(
                    text = "Audio guide playing",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (reenactmentState.config != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Living-history scene: ${reenactmentState.playbackState}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        reenactmentState.timeline.getOrNull(reenactmentState.activeStepIndex)?.let { step ->
                            Text(
                                text = step.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (reenactmentState.playbackState != ReenactmentPlaybackState.Dismissed) {
                            TextButton(onClick = onDismissReenactment) {
                                Text("Dismiss Scene")
                            }
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visiblePrimaryActions.forEach { action ->
                    Button(
                        onClick = { onAction(action) },
                        modifier = Modifier.widthIn(min = 112.dp)
                    ) {
                        Text(action.label)
                    }
                }
                if (hiddenActions.isNotEmpty()) {
                    OutlinedButton(onClick = { hiddenMenuExpanded = !hiddenMenuExpanded }) {
                        Text(if (hiddenMenuExpanded) "Hide Menu" else "More")
                    }
                }
                OutlinedButton(onClick = onReplay) {
                    Text("Replay")
                }
            }

            if (hiddenMenuExpanded && hiddenActions.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = MaterialTheme.shapes.small
                ) {
                    FlowRow(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hiddenActions.forEach { action ->
                            OutlinedButton(
                                onClick = { onAction(action) },
                                modifier = Modifier.widthIn(min = 120.dp)
                            ) {
                                Text(action.label)
                            }
                        }
                    }
                }
            }

            if (pinnedToSpace) {
                Text(
                    text = "Pinned to space",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
