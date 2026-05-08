package com.heritage.core.testing

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
suspend fun <T> Flow<T>.awaitLatestIn(
    scope: TestScope,
    block: suspend ReceiveTurbine<T>.() -> Unit
) {
    test {
        scope.runCurrent()
        block()
        cancelAndIgnoreRemainingEvents()
    }
}
