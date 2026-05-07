package com.heritage.core.ar

import org.junit.Assert.assertEquals
import org.junit.Test

class QrEdgeTriggerGateTest {
    @Test
    fun emitsOnlyOnEdgeWhenCodeStaysVisible() {
        val gate = QrEdgeTriggerGate(emitCooldownMs = 3_000L)

        val first = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 0L
        )
        val second = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 5_000L
        )

        assertEquals(setOf("EXHIBIT_A"), first)
        assertEquals(emptySet<String>(), second)
    }

    @Test
    fun reEmitsOnlyAfterDisappearReappearAndCooldown() {
        val gate = QrEdgeTriggerGate(emitCooldownMs = 3_000L)

        val first = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 0L
        )
        val cleared = gate.updateAndGetNewEdges(
            detectedValues = emptySet(),
            nowMs = 200L
        )
        val blockedByCooldown = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 1_000L
        )
        gate.updateAndGetNewEdges(
            detectedValues = emptySet(),
            nowMs = 3_200L
        )
        val emittedAfterCooldown = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 3_500L
        )

        assertEquals(setOf("EXHIBIT_A"), first)
        assertEquals(emptySet<String>(), cleared)
        assertEquals(emptySet<String>(), blockedByCooldown)
        assertEquals(setOf("EXHIBIT_A"), emittedAfterCooldown)
    }

    @Test
    fun emitsOnlyNewCodesWhenMixedFrameAppears() {
        val gate = QrEdgeTriggerGate(emitCooldownMs = 3_000L)

        val first = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A"),
            nowMs = 0L
        )
        val mixed = gate.updateAndGetNewEdges(
            detectedValues = setOf("EXHIBIT_A", "EXHIBIT_B"),
            nowMs = 500L
        )

        assertEquals(setOf("EXHIBIT_A"), first)
        assertEquals(setOf("EXHIBIT_B"), mixed)
    }
}
