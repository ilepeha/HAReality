package com.heritage.core.testing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.launchUnconfinedCollector(block: suspend CoroutineScope.() -> Unit): Job =
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler), block = block)
