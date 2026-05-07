package com.heritage.core.media

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.heritage.core.model.AudioPlayerState
import com.heritage.core.model.MediaAsset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

interface AudioPlayer {
    val state: StateFlow<AudioPlayerState>
    fun play(asset: MediaAsset)
    fun stop()
    fun release()
}

class Media3AudioGuidePlayer(context: Context) : AudioPlayer {
    private val player = ExoPlayer.Builder(context).build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AudioPlayerState())
    override val state: StateFlow<AudioPlayerState> = _state.asStateFlow()
    private var positionJob: Job? = null

    init {
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = _state.value.copy(isPlaying = isPlaying)
                    if (isPlaying) startPositionUpdates()
                }

                override fun onPlayerError(error: PlaybackException) {
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        errorMessage = error.errorCodeName
                    )
                }
            }
        )
    }

    override fun play(asset: MediaAsset) {
        _state.value = AudioPlayerState(
            assetId = asset.id,
            isPlaying = false,
            durationMs = asset.durationMs
        )
        player.setMediaItem(MediaItem.fromUri(asset.uri))
        player.prepare()
        player.play()
        startPositionUpdates()
    }

    override fun stop() {
        player.stop()
        positionJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false, positionMs = 0)
    }

    override fun release() {
        positionJob?.cancel()
        player.release()
    }

    private fun startPositionUpdates() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                _state.value = _state.value.copy(
                    isPlaying = player.isPlaying,
                    positionMs = player.currentPosition.coerceAtLeast(0),
                    durationMs = player.duration.takeIf { it > 0 } ?: _state.value.durationMs
                )
                delay(500)
            }
        }
    }
}
