package com.heritage.data.content.auth

import com.heritage.core.common.Observability
import com.heritage.data.content.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteAuthGatewayImpl @Inject constructor() : RemoteAuthGateway {
    override suspend fun register(request: RemoteAuthRegistrationRequest): RemoteAuthResult {
        if (!isConfigured()) return unavailable()
        return RemoteAuthResult.Failure("Remote auth register endpoint is not wired yet.")
    }

    override suspend fun verifyEmailCode(email: String, code: String): RemoteAuthResult {
        if (!isConfigured()) return unavailable()
        return RemoteAuthResult.Failure("Remote auth verification endpoint is not wired yet.")
    }

    override suspend fun login(request: RemoteAuthLoginRequest): RemoteAuthResult {
        if (!isConfigured()) return unavailable()
        return RemoteAuthResult.Failure("Remote auth login endpoint is not wired yet.")
    }

    override suspend fun refresh(refreshToken: String): RemoteAuthResult {
        if (!isConfigured()) return unavailable()
        return RemoteAuthResult.Failure("Remote auth refresh endpoint is not wired yet.")
    }

    override suspend fun logout(accessToken: String?): Boolean {
        if (!isConfigured()) return false
        Observability.record("remote_auth_logout_requested")
        return false
    }

    private fun isConfigured(): Boolean =
        BuildConfig.ENABLE_REMOTE_AUTH &&
            BuildConfig.AUTH_API_BASE_URL.isNotBlank() &&
            BuildConfig.AUTH_CLIENT_ID.isNotBlank()

    private fun unavailable(): RemoteAuthResult {
        Observability.record(
            name = "remote_auth_not_configured",
            attributes = mapOf(
                "enabled" to BuildConfig.ENABLE_REMOTE_AUTH.toString(),
                "hasBaseUrl" to BuildConfig.AUTH_API_BASE_URL.isNotBlank().toString(),
                "hasClientId" to BuildConfig.AUTH_CLIENT_ID.isNotBlank().toString()
            )
        )
        return RemoteAuthResult.Failure("Remote authentication is not configured for this environment.")
    }
}
