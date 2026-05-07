package com.heritage.core.navigation

import android.net.Uri

object HeritageRoutes {
    const val Auth = "auth"
    const val Register = "register"
    const val Home = "home"
    const val AccountSettings = "account-settings"
    const val GlobalSearch = "global-search"
    const val AiChat = "ai-chat"
    const val CameraAr = "camera-ar"
    const val InteractionHistory = "interaction-history"
    const val WorldLandmarks = "world-landmarks"
    const val NearbyMap = "nearby-map"
    const val NearbyMapSelectedPlaceArg = "selectedPlaceId"
    const val NearbyMapRoutePattern = "$NearbyMap?$NearbyMapSelectedPlaceArg={$NearbyMapSelectedPlaceArg}"
    const val AppSettings = "app-settings"
    const val PersonalInformation = "personal-information"
    const val Security = "security"
    const val Saved = "saved"
    const val Scanner = "scanner"
    const val ArViewer = "arviewer"
    const val ArViewerTargetArg = "targetId"
    const val ArViewerRoutePattern = "$ArViewer?$ArViewerTargetArg={$ArViewerTargetArg}"
    const val InAppAr = "in-app-ar"
    const val InAppArItemArg = "itemId"
    const val InAppArRoutePattern = "$InAppAr/{$InAppArItemArg}"
    const val DeviceReadiness = "device-readiness"
    const val StoryPattern = "story/{targetId}"
    const val StoryTargetArg = "targetId"

    fun story(targetId: String): String = "story/${Uri.encode(targetId)}"

    fun arViewer(targetId: String? = null): String {
        val encoded = targetId?.takeIf { it.isNotBlank() }?.let(Uri::encode)
        return if (encoded == null) ArViewer else "$ArViewer?$ArViewerTargetArg=$encoded"
    }

    fun nearbyMap(selectedPlaceId: String? = null): String {
        val encoded = selectedPlaceId?.takeIf { it.isNotBlank() }?.let(Uri::encode)
        return if (encoded == null) NearbyMap else "$NearbyMap?$NearbyMapSelectedPlaceArg=$encoded"
    }

    fun inAppAr(itemId: String): String = "$InAppAr/${Uri.encode(itemId)}"
}
