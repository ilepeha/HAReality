package com.heritage.app.navigation

import com.heritage.core.navigation.HeritageRoutes
import com.heritage.data.content.AccessMode

internal object RouteAccessPolicy {
    fun canAccess(route: String, accessMode: AccessMode?): Boolean {
        if (accessMode == AccessMode.Account) return true
        val baseRoute = route.substringBefore("?").substringBefore("/")
        return baseRoute == HeritageRoutes.Auth || baseRoute == HeritageRoutes.Register
    }
}
