package com.heritage.feature.settings

import com.heritage.core.ar.ArReadinessCheck
import com.heritage.core.ar.ArReadinessChecker
import com.heritage.core.ar.ArReadinessReport
import com.heritage.core.ar.ArReadinessStatus
import com.heritage.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceReadinessViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun countsBlockingReadinessChecks() = runTest {
        val viewModel = DeviceReadinessViewModel(
            readinessChecker = FakeReadinessChecker(
                checks = listOf(
                    ArReadinessCheck(
                        id = "arcore",
                        label = "ARCore",
                        status = ArReadinessStatus.Ready,
                        detail = "Ready"
                    ),
                    ArReadinessCheck(
                        id = "api_key",
                        label = "API key",
                        status = ArReadinessStatus.ActionNeeded,
                        detail = "Missing"
                    )
                )
            )
        )

        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.checks.size)
        assertEquals(1, viewModel.uiState.value.blockingIssueCount)
    }
}

private class FakeReadinessChecker(
    private val checks: List<ArReadinessCheck>
) : ArReadinessChecker {
    override fun check(): ArReadinessReport = ArReadinessReport(checks = checks)
}
