package com.heritage.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun ScreenshotSurface(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) { content() }
}
