package com.heritage.core.ar

import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.ReenactmentTimelineStep

interface CharacterSceneRenderer {
    fun prepare(config: ReenactmentConfig, timeline: List<ReenactmentTimelineStep>)
    fun attachToLastAnchor()
    fun playFrom(stepIndex: Int)
    fun dismiss()
    fun setDepthOcclusionEnabled(enabled: Boolean)
}

class NoOpCharacterSceneRenderer : CharacterSceneRenderer {
    override fun prepare(config: ReenactmentConfig, timeline: List<ReenactmentTimelineStep>) = Unit
    override fun attachToLastAnchor() = Unit
    override fun playFrom(stepIndex: Int) = Unit
    override fun dismiss() = Unit
    override fun setDepthOcclusionEnabled(enabled: Boolean) = Unit
}
