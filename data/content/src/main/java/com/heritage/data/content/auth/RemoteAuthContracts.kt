package com.heritage.data.content.auth

data class RemoteAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochMs: Long,
    val accountEmail: String,
    val accountDisplayName: String,
    val accountFirstName: String?,
    val accountLastName: String?,
    val accountBirthDate: String?
)

data class RemoteAuthRegistrationRequest(
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val birthDate: String
)

data class RemoteAuthLoginRequest(
    val email: String,
    val password: String
)

sealed interface RemoteAuthResult {
    data class Success(val session: RemoteAuthSession) : RemoteAuthResult
    data class VerificationRequired(val message: String) : RemoteAuthResult
    data class Failure(val message: String) : RemoteAuthResult
}

interface RemoteAuthGateway {
    suspend fun register(request: RemoteAuthRegistrationRequest): RemoteAuthResult
    suspend fun verifyEmailCode(email: String, code: String): RemoteAuthResult
    suspend fun login(request: RemoteAuthLoginRequest): RemoteAuthResult
    suspend fun refresh(refreshToken: String): RemoteAuthResult
    suspend fun logout(accessToken: String?): Boolean
}
