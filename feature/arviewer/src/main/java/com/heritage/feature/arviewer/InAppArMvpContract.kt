package com.heritage.feature.arviewer

/**
 * In-app AR MVP contract:
 * 1) Camera AR route opens this screen with an AR catalog item id.
 * 2) The screen loads item metadata and checks in-app AR readiness.
 * 3) If ready, AR session attaches in-app and the user can tap "Place object".
 * 4) Plane placement success emits ArEvent.PlaneAnchorPlaced and saves history.
 * 5) "Reset" re-arms placement flow.
 * 6) "Open in Google AR Viewer" always preserves external fallback behavior.
 * 7) If in-app AR is unavailable, fallback stays available and primary message explains why.
 */
internal object InAppArMvpContract
