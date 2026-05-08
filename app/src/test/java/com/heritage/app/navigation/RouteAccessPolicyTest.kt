package com.heritage.app.navigation

import com.heritage.core.navigation.HeritageRoutes
import com.heritage.data.content.AccessMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteAccessPolicyTest {
    @Test
    fun unauthenticatedCanAccessOnlyAuthRoutes() {
        assertTrue(RouteAccessPolicy.canAccess(HeritageRoutes.Auth, null))
        assertTrue(RouteAccessPolicy.canAccess(HeritageRoutes.Register, null))
        assertFalse(RouteAccessPolicy.canAccess(HeritageRoutes.Scanner, null))
        assertFalse(RouteAccessPolicy.canAccess(HeritageRoutes.StoryPattern, null))
        assertFalse(RouteAccessPolicy.canAccess(HeritageRoutes.ArViewer, null))
        assertFalse(RouteAccessPolicy.canAccess(HeritageRoutes.DeviceReadiness, null))
        assertFalse(RouteAccessPolicy.canAccess(HeritageRoutes.Home, null))
    }

    @Test
    fun accountCanAccessAllRoutes() {
        assertTrue(RouteAccessPolicy.canAccess(HeritageRoutes.Scanner, AccessMode.Account))
        assertTrue(RouteAccessPolicy.canAccess("story/painting_mona_lisa", AccessMode.Account))
    }

    @Test
    fun unauthenticatedRouteParsingHandlesPathAndQueryVariants() {
        assertFalse(RouteAccessPolicy.canAccess("story/painting_mona_lisa?from=search", null))
        assertFalse(RouteAccessPolicy.canAccess("ar-viewer/painting_mona_lisa", null))
        assertTrue(RouteAccessPolicy.canAccess("auth?source=deep_link", null))
    }
}
