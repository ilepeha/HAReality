package com.heritage.feature.arviewer.vm

sealed interface ArViewerEffect {
    data class OpenDetail(val targetId: String) : ArViewerEffect
    data class OpenMap(val latitude: Double, val longitude: Double, val label: String) : ArViewerEffect
    data class OpenExternalReference(val url: String) : ArViewerEffect
}
