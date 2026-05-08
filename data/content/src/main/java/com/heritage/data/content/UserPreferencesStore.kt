package com.heritage.data.content

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import com.heritage.data.content.auth.RemoteAuthGateway
import com.heritage.data.content.auth.RemoteAuthLoginRequest
import com.heritage.data.content.auth.RemoteAuthRegistrationRequest
import com.heritage.data.content.auth.RemoteAuthResult
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class UserPreferences(
    val audioAutoplay: Boolean = false,
    val offlineMode: Boolean = false,
    val scannerDebugEnabled: Boolean = false,
    val darkThemeEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val analyticsEnabled: Boolean = false,
    val accessMode: AccessMode? = null,
    val accountDisplayName: String? = null,
    val accountEmail: String? = null,
    val accountFirstName: String? = null,
    val accountLastName: String? = null,
    val accountBirthDate: String? = null
)

data class InteractionHistoryEntry(
    val title: String,
    val category: String,
    val timeLabel: String
)

data class ChatMessageEntry(
    val fromUser: Boolean,
    val body: String,
    val timestampEpochMs: Long
)

sealed interface AuthResult {
    data object Success : AuthResult
    data class VerificationRequired(val message: String) : AuthResult
    data class Failure(val message: String) : AuthResult
}

object LocalAuthRules {
    private val EmailRegex = Regex(
        pattern = "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(?:\\.[A-Za-z0-9\\-]+)+$"
    )
    private val NameRegex = Regex("^[\\p{L}][\\p{L} .'-]{1,49}$")
    private val DateFormatIso: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val DateFormatDayFirst: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT)
    private val DateFormatMonthFirst: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.ROOT)
    private val DateFormatDayFirstDot: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT)
    private val DateFormatMonthFirstDot: DateTimeFormatter = DateTimeFormatter.ofPattern("MM.dd.uuuu", Locale.ROOT)

    fun normalizeEmail(email: String): String = email.trim().lowercase()
    fun isValidEmail(email: String): Boolean = EmailRegex.matches(normalizeEmail(email))

    fun validateInputs(username: String, password: String): AuthResult? {
        if (username.isBlank() || password.isBlank()) {
            return AuthResult.Failure("Email and password are required.")
        }
        if (!isValidEmail(username)) {
            return AuthResult.Failure("Please enter a valid email.")
        }
        validateStrongPassword(password)?.let { return it }
        return null
    }

    fun canLogin(
        storedUsername: String?,
        storedHash: String?,
        enteredUsername: String,
        enteredHash: String
    ): AuthResult? {
        if (storedUsername.isNullOrBlank() || storedHash.isNullOrBlank()) {
            return AuthResult.Failure("Unable to sign in with provided credentials.")
        }
        if (storedUsername != enteredUsername || storedHash != enteredHash) {
            return AuthResult.Failure("Unable to sign in with provided credentials.")
        }
        return null
    }

    fun validateStrongPassword(password: String): AuthResult.Failure? {
        if (password.length < 8) return AuthResult.Failure("Password must be at least 8 characters.")
        if (!password.any(Char::isUpperCase)) return AuthResult.Failure("Password needs at least one uppercase letter.")
        if (!password.any(Char::isLowerCase)) return AuthResult.Failure("Password needs at least one lowercase letter.")
        if (!password.any(Char::isDigit)) return AuthResult.Failure("Password needs at least one number.")
        if (!password.any { !it.isLetterOrDigit() }) {
            return AuthResult.Failure("Password needs at least one special character.")
        }
        return null
    }

    fun validateName(fieldName: String, value: String, required: Boolean): AuthResult.Failure? {
        val normalized = value.trim().replace("\\s+".toRegex(), " ")
        if (normalized.isBlank()) return if (required) AuthResult.Failure("$fieldName is required.") else null
        if (normalized.length < 2) return AuthResult.Failure("$fieldName must be at least 2 characters.")
        if (!NameRegex.matches(normalized) || normalized.all { !it.isLetter() }) {
            return AuthResult.Failure("Please enter a valid $fieldName.")
        }
        return null
    }

    fun normalizeBirthDateInput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.contains("/") || trimmed.contains("-") || trimmed.contains(".")) return trimmed
        val digits = trimmed.filter(Char::isDigit)
        return when {
            digits.length >= 8 -> "${digits.take(2)}.${digits.drop(2).take(2)}.${digits.drop(4).take(4)}"
            digits.length in 5..7 -> "${digits.take(2)}.${digits.drop(2).take(2)}.${digits.drop(4)}"
            digits.length in 3..4 -> "${digits.take(2)}.${digits.drop(2)}"
            else -> digits
        }
    }

    fun parseBirthDateOrNull(birthDate: String): LocalDate? {
        val value = birthDate.trim()
        if (value.isBlank()) return null
        val normalized = value
            .replace('.', '/')
            .replace("""\s+""".toRegex(), "")
        val parsers = listOf(DateFormatIso, DateFormatDayFirst, DateFormatMonthFirst, DateFormatDayFirstDot, DateFormatMonthFirstDot)
        for (formatter in parsers) {
            val parsed = try {
                LocalDate.parse(
                    if (formatter == DateFormatDayFirstDot || formatter == DateFormatMonthFirstDot) value else normalized,
                    formatter
                )
            } catch (_: DateTimeParseException) {
                null
            }
            if (parsed != null) return parsed
        }
        return null
    }

    fun validateBirthDate(birthDate: String): AuthResult.Failure? {
        val value = birthDate.trim()
        if (value.isBlank()) return null
        val parsed = parseBirthDateOrNull(value) ?: return AuthResult.Failure("Please enter a valid birth date.")
        if (parsed.isAfter(LocalDate.now())) {
            return AuthResult.Failure("Birth date cannot be in the future.")
        }
        return null
    }

    fun canonicalBirthDateOrNull(birthDate: String): String? = parseBirthDateOrNull(birthDate)?.format(DateFormatIso)
}

enum class AccessMode {
    Account
}

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    val interactionHistory: Flow<List<InteractionHistoryEntry>>
    val savedItems: Flow<List<InteractionHistoryEntry>>
    val chatMessages: Flow<List<ChatMessageEntry>>

    suspend fun setAudioAutoplay(enabled: Boolean)
    suspend fun setOfflineMode(enabled: Boolean)
    suspend fun setScannerDebugEnabled(enabled: Boolean)
    suspend fun setDarkThemeEnabled(enabled: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setAnalyticsEnabled(enabled: Boolean)
    suspend fun continueAsAccount(displayName: String)
    suspend fun updateAccountProfile(
        email: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult
    suspend fun register(
        username: String,
        password: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult
    suspend fun verifyEmailCode(email: String, code: String): AuthResult
    suspend fun login(username: String, password: String): AuthResult
    suspend fun logout()
    suspend fun changePassword(currentPassword: String, newPassword: String): AuthResult
    suspend fun currentAccountEmail(): String?
    suspend fun addInteractionHistoryEntry(entry: InteractionHistoryEntry)
    suspend fun deleteHistoryItem(entry: InteractionHistoryEntry)
    suspend fun saveHistoryItem(entry: InteractionHistoryEntry)
    suspend fun unsaveHistoryItem(entry: InteractionHistoryEntry)
    suspend fun addChatMessage(message: ChatMessageEntry)
    suspend fun clearChatMessages()
}

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext context: Context,
    private val remoteAuthGateway: RemoteAuthGateway
) : UserPreferencesRepository {
    private val secureRandom = SecureRandom()
    private val appContext = context.applicationContext
    private val secureCredentials: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            SECURE_CREDENTIALS_STORE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    private val dataStore: DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("heritage_preferences")
        }

    override val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val accessMode = prefs[Keys.AccessMode]?.let { rawMode ->
            AccessMode.entries.firstOrNull { it.name == rawMode }
        }
        val currentEmail = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
        val secureDisplayName = currentEmail?.let(::secureAccountDisplayName)
        val secureFirstName = currentEmail?.let(::secureAccountFirstName)
        val secureLastName = currentEmail?.let(::secureAccountLastName)
        val secureBirthDate = currentEmail?.let(::secureAccountBirthDate)
        UserPreferences(
            audioAutoplay = prefs[Keys.AudioAutoplay] ?: false,
            offlineMode = prefs[Keys.OfflineMode] ?: false,
            scannerDebugEnabled = prefs[Keys.ScannerDebugEnabled] ?: false,
            darkThemeEnabled = prefs[Keys.DarkThemeEnabled] ?: false,
            notificationsEnabled = prefs[Keys.NotificationsEnabled] ?: true,
            analyticsEnabled = prefs[Keys.AnalyticsEnabled] ?: false,
            accessMode = accessMode,
            accountDisplayName = secureDisplayName ?: prefs[Keys.AccountDisplayName],
            accountEmail = currentEmail,
            accountFirstName = secureFirstName ?: secureDisplayName
                ?.takeIf { it.contains(" ") }
                ?.substringBefore(" ")
                ?.trim()
                ?.takeIf { it.isNotBlank() },
            accountLastName = secureLastName ?: secureDisplayName
                ?.takeIf { it.contains(" ") }
                ?.substringAfter(" ")
                ?.trim()
                ?.takeIf { it.isNotBlank() },
            accountBirthDate = secureBirthDate
        )
    }

    override val interactionHistory: Flow<List<InteractionHistoryEntry>> = dataStore.data.map { prefs ->
        prefs[Keys.SensitiveDataRevision]
        val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
        if (email.isNullOrBlank()) {
            emptyList()
        } else {
            decodeInteractionHistory(secureInteractionHistory(email))
        }
    }

    override val savedItems: Flow<List<InteractionHistoryEntry>> = dataStore.data.map { prefs ->
        prefs[Keys.SensitiveDataRevision]
        val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
        if (email.isNullOrBlank()) emptyList()
        else decodeInteractionHistory(secureSavedHistory(email))
    }

    override val chatMessages: Flow<List<ChatMessageEntry>> = dataStore.data.map { prefs ->
        prefs[Keys.SensitiveDataRevision]
        val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
        if (email.isNullOrBlank()) emptyList()
        else decodeChatMessages(secureChatHistory(email))
    }

    override suspend fun setAudioAutoplay(enabled: Boolean) {
        dataStore.edit { it[Keys.AudioAutoplay] = enabled }
    }

    override suspend fun setOfflineMode(enabled: Boolean) {
        dataStore.edit { it[Keys.OfflineMode] = enabled }
    }

    override suspend fun setScannerDebugEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ScannerDebugEnabled] = enabled }
    }

    override suspend fun setDarkThemeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DarkThemeEnabled] = enabled }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NotificationsEnabled] = enabled }
    }

    override suspend fun setAnalyticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AnalyticsEnabled] = enabled }
    }

    override suspend fun continueAsAccount(displayName: String) {
        dataStore.edit {
            it[Keys.AccessMode] = AccessMode.Account.name
            it[Keys.AccountDisplayName] = displayName
        }
    }

    override suspend fun updateAccountProfile(
        email: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult {
        val normalizedEmail = LocalAuthRules.normalizeEmail(email)
        val normalizedFirstName = firstName.trim().replace("\\s+".toRegex(), " ")
        val normalizedLastName = lastName.trim().replace("\\s+".toRegex(), " ")
        val canonicalBirthDate = LocalAuthRules.canonicalBirthDateOrNull(birthDate)

        if (!LocalAuthRules.isValidEmail(normalizedEmail)) {
            return AuthResult.Failure("Enter a valid email address.")
        }
        LocalAuthRules.validateName("First name", normalizedFirstName, required = false)?.let { return it }
        LocalAuthRules.validateName("Last name", normalizedLastName, required = false)?.let { return it }
        LocalAuthRules.validateBirthDate(birthDate)?.let { return it }

        var result: AuthResult = AuthResult.Success
        dataStore.edit { prefs ->
            migrateLegacyCurrentAccount(prefs)
            val currentEmail = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
            if (currentEmail.isNullOrBlank()) {
                result = AuthResult.Failure("No account found on this device.")
                return@edit
            }
            if (normalizedEmail != currentEmail && securePasswordHash(normalizedEmail) != null) {
                result = AuthResult.Failure("That email is already registered on this device.")
                return@edit
            }
            if (normalizedEmail != currentEmail) {
                moveAccountCredentials(fromEmail = currentEmail, toEmail = normalizedEmail)
                clearSensitiveKeysForAccount(prefs, currentEmail)
                clearSensitiveKeysForAccount(prefs, normalizedEmail)
                moveUserScopedData(prefs, fromEmail = currentEmail, toEmail = normalizedEmail)
                bumpSensitiveDataRevision(prefs)
            }
            prefs[Keys.AccountUsername] = normalizedEmail
            val displayName = "$normalizedFirstName $normalizedLastName".trim()
                .ifBlank { normalizedEmail.substringBefore("@") }
            prefs[Keys.AccountDisplayName] = displayName
            if (normalizedFirstName.isBlank()) prefs.remove(Keys.AccountFirstName) else prefs[Keys.AccountFirstName] = normalizedFirstName
            if (normalizedLastName.isBlank()) prefs.remove(Keys.AccountLastName) else prefs[Keys.AccountLastName] = normalizedLastName
            canonicalBirthDate?.let { prefs[Keys.AccountBirthDate] = it } ?: prefs.remove(Keys.AccountBirthDate)
            writeAccountProfile(
                prefs = prefs,
                email = normalizedEmail,
                displayName = displayName,
                firstName = normalizedFirstName,
                lastName = normalizedLastName,
                birthDate = canonicalBirthDate
            )
        }
        return result
    }

    override suspend fun register(
        username: String,
        password: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult {
        val normalizedUsername = LocalAuthRules.normalizeEmail(username)
        val canonicalBirthDate = LocalAuthRules.canonicalBirthDateOrNull(birthDate)
        LocalAuthRules.validateInputs(normalizedUsername, password)?.let { return it }
        LocalAuthRules.validateName("First name", firstName, required = false)?.let { return it }
        LocalAuthRules.validateName("Last name", lastName, required = false)?.let { return it }
        LocalAuthRules.validateBirthDate(birthDate)?.let { return it }
        if (BuildConfig.ENABLE_REMOTE_AUTH) {
            return when (
                val result = remoteAuthGateway.register(
                    RemoteAuthRegistrationRequest(
                        email = normalizedUsername,
                        password = password,
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        birthDate = canonicalBirthDate.orEmpty()
                    )
                )
            ) {
                is RemoteAuthResult.Success -> {
                    persistRemoteSession(result.session)
                    AuthResult.Success
                }
                is RemoteAuthResult.VerificationRequired -> AuthResult.VerificationRequired(result.message)
                is RemoteAuthResult.Failure -> AuthResult.Failure(result.message)
            }
        }

        var result: AuthResult = AuthResult.Success
        dataStore.edit { prefs ->
            migrateLegacyCurrentAccount(prefs)
            val now = System.currentTimeMillis()
            val blockedUntil = prefs[Keys.RegisterBlockedUntilEpochMs] ?: 0L
            if (blockedUntil > now) {
                result = AuthResult.Failure("Too many attempts. Please try again in a minute.")
                return@edit
            }
            val existingHash = securePasswordHash(normalizedUsername)
            if (!existingHash.isNullOrBlank()) {
                trackRegisterFailure(prefs, now)
                result = AuthResult.Failure("An account with this email already exists on this device.")
                return@edit
            }
            val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
            val hash = pbkdf2(password, salt)
            val verificationCode = (100000 + secureRandom.nextInt(900000)).toString()
            val verificationSalt = ByteArray(16).also { secureRandom.nextBytes(it) }

            val displayName = "${firstName.trim()} ${lastName.trim()}".trim()
                .ifBlank { normalizedUsername.substringBefore("@") }
            val normalizedFirstName = firstName.trim().replace("\\s+".toRegex(), " ")
            val normalizedLastName = lastName.trim().replace("\\s+".toRegex(), " ")
            secureSetCredentials(
                normalizedEmail = normalizedUsername,
                passwordHash = base64(hash),
                passwordSalt = base64(salt),
                iterations = PASSWORD_ITERATIONS,
                verified = false
            )
            secureSetPendingVerification(
                normalizedEmail = normalizedUsername,
                hash = base64(pbkdf2(verificationCode, verificationSalt)),
                salt = base64(verificationSalt),
                expiresAtEpochMs = now + VERIFICATION_TOKEN_TTL_MS
            )
            writeAccountProfile(
                prefs = prefs,
                email = normalizedUsername,
                displayName = displayName,
                firstName = normalizedFirstName,
                lastName = normalizedLastName,
                birthDate = canonicalBirthDate
            )
            writeCurrentAccountSnapshot(
                prefs = prefs,
                email = normalizedUsername,
                displayName = displayName,
                firstName = normalizedFirstName,
                lastName = normalizedLastName,
                birthDate = canonicalBirthDate
            )
            prefs[Keys.RegisterAttemptCount] = 0
            prefs[Keys.RegisterAttemptWindowStartEpochMs] = 0L
            prefs[Keys.RegisterBlockedUntilEpochMs] = 0L
            result = AuthResult.VerificationRequired(
                "Verification code sent. Enter the 6-digit code to activate your account."
            )
        }
        return result
    }

    override suspend fun verifyEmailCode(email: String, code: String): AuthResult {
        val normalizedEmail = LocalAuthRules.normalizeEmail(email)
        val normalizedCode = code.trim()
        if (normalizedCode.length != 6 || !normalizedCode.all(Char::isDigit)) {
            return AuthResult.Failure("Enter a valid 6-digit verification code.")
        }
        if (BuildConfig.ENABLE_REMOTE_AUTH) {
            return when (val result = remoteAuthGateway.verifyEmailCode(normalizedEmail, normalizedCode)) {
                is RemoteAuthResult.Success -> {
                    persistRemoteSession(result.session)
                    AuthResult.Success
                }
                is RemoteAuthResult.VerificationRequired -> AuthResult.VerificationRequired(result.message)
                is RemoteAuthResult.Failure -> AuthResult.Failure(result.message)
            }
        }
        var result: AuthResult = AuthResult.Success
        dataStore.edit { prefs ->
            migrateLegacyCurrentAccount(prefs)
            val expiresAt = prefs[pendingVerificationExpiryKey(normalizedEmail)] ?: 0L
            val secureExpiresAt = securePendingVerificationExpiry(normalizedEmail) ?: expiresAt
            val secureSalt = securePendingVerificationSalt(normalizedEmail)
            val secureHash = securePendingVerificationHash(normalizedEmail)
            if (secureExpiresAt < System.currentTimeMillis()) {
                result = AuthResult.Failure("Verification code expired. Request a new code.")
                return@edit
            }
            val salt = secureSalt
            val hash = secureHash
            if (salt.isNullOrBlank() || hash.isNullOrBlank()) {
                result = AuthResult.Failure("Verification failed. Request a new code.")
                return@edit
            }
            val enteredHash = base64(pbkdf2(normalizedCode, base64Decode(salt)))
            if (enteredHash != hash) {
                result = AuthResult.Failure("Verification failed. Please check the code.")
                return@edit
            }
            secureSetVerified(normalizedEmail, true)
            secureClearPendingVerification(normalizedEmail)
            prefs.remove(pendingVerificationSaltKey(normalizedEmail))
            prefs.remove(pendingVerificationHashKey(normalizedEmail))
            prefs.remove(pendingVerificationExpiryKey(normalizedEmail))
            restoreCurrentAccountSnapshot(prefs, normalizedEmail)
            result = AuthResult.Success
        }
        return result
    }

    override suspend fun login(username: String, password: String): AuthResult {
        val normalizedUsername = LocalAuthRules.normalizeEmail(username)
        LocalAuthRules.validateInputs(normalizedUsername, password)?.let { return it }
        if (BuildConfig.ENABLE_REMOTE_AUTH) {
            return when (
                val result = remoteAuthGateway.login(
                    RemoteAuthLoginRequest(
                        email = normalizedUsername,
                        password = password
                    )
                )
            ) {
                is RemoteAuthResult.Success -> {
                    persistRemoteSession(result.session)
                    AuthResult.Success
                }
                is RemoteAuthResult.VerificationRequired -> AuthResult.VerificationRequired(result.message)
                is RemoteAuthResult.Failure -> AuthResult.Failure(result.message)
            }
        }

        var result: AuthResult = AuthResult.Success
        dataStore.edit { prefs ->
            migrateLegacyCurrentAccount(prefs)
            val now = System.currentTimeMillis()
            val blockedUntil = prefs[Keys.LoginBlockedUntilEpochMs] ?: 0L
            if (blockedUntil > now) {
                result = AuthResult.Failure("Too many sign-in attempts. Please try again in a minute.")
                return@edit
            }
            val storedHash = securePasswordHash(normalizedUsername)
            val storedSalt = securePasswordSalt(normalizedUsername)
            val iterations = securePasswordIterations(normalizedUsername) ?: PASSWORD_ITERATIONS
            val verified = secureVerified(normalizedUsername) ?: false
            if (storedHash.isNullOrBlank() || storedSalt.isNullOrBlank()) {
                trackLoginFailure(prefs, now)
                result = AuthResult.Failure("Unable to sign in with provided credentials.")
                return@edit
            }
            if (!verified) {
                trackLoginFailure(prefs, now)
                result = AuthResult.Failure("Please verify your email before signing in.")
                return@edit
            }
            LocalAuthRules.canLogin(
                storedUsername = normalizedUsername,
                storedHash = storedHash,
                enteredUsername = normalizedUsername,
                enteredHash = base64(pbkdf2(password, base64Decode(storedSalt), iterations))
            )?.let { failure ->
                trackLoginFailure(prefs, now)
                result = failure
                return@edit
            }
            resetLoginFailures(prefs)
            restoreCurrentAccountSnapshot(prefs, normalizedUsername)
        }
        return result
    }

    override suspend fun logout() {
        if (BuildConfig.ENABLE_REMOTE_AUTH) {
            remoteAuthGateway.logout(accessToken = secureSessionAccessToken())
        }
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
            if (!email.isNullOrBlank()) {
                secureClearPendingVerification(email)
            }
            prefs.remove(Keys.AccessMode)
            prefs.remove(Keys.AccountUsername)
            prefs.remove(Keys.AccountDisplayName)
            prefs.remove(Keys.AccountFirstName)
            prefs.remove(Keys.AccountLastName)
            prefs.remove(Keys.AccountBirthDate)
            prefs.remove(Keys.AccountPasswordHash)
            prefs.remove(Keys.AccountPasswordSalt)
            prefs.remove(Keys.AccountPasswordIterations)
            prefs.remove(Keys.AccountVerified)
            prefs.remove(Keys.PendingVerificationHash)
            prefs.remove(Keys.PendingVerificationSalt)
            prefs.remove(Keys.PendingVerificationExpiryEpochMs)
            clearSecureSession()
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AuthResult {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            return AuthResult.Failure("Current and new passwords are required.")
        }
        LocalAuthRules.validateStrongPassword(newPassword)?.let { return it }

        var result: AuthResult = AuthResult.Success
        dataStore.edit { prefs ->
            migrateLegacyCurrentAccount(prefs)
            val storedUsername = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail)
            val storedHash = storedUsername?.let(::securePasswordHash)
            val storedSalt = storedUsername?.let(::securePasswordSalt)
            val iterations = storedUsername?.let { securePasswordIterations(it) } ?: PASSWORD_ITERATIONS
            if (storedUsername.isNullOrBlank() || storedHash.isNullOrBlank() || storedSalt.isNullOrBlank()) {
                result = AuthResult.Failure("No account found on this device.")
                return@edit
            }
            val currentHash = base64(pbkdf2(currentPassword, base64Decode(storedSalt), iterations))
            if (storedHash != currentHash) {
                result = AuthResult.Failure("Current password is incorrect.")
                return@edit
            }
            val newSalt = ByteArray(16).also { secureRandom.nextBytes(it) }
            val newSaltBase64 = base64(newSalt)
            val newHashBase64 = base64(pbkdf2(newPassword, newSalt, PASSWORD_ITERATIONS))
            secureSetCredentials(
                normalizedEmail = storedUsername,
                passwordHash = newHashBase64,
                passwordSalt = newSaltBase64,
                iterations = PASSWORD_ITERATIONS,
                verified = true
            )
            clearSensitiveKeysForAccount(prefs, storedUsername)
        }
        return result
    }

    override suspend fun currentAccountEmail(): String? = preferences.first().accountEmail

    override suspend fun addInteractionHistoryEntry(entry: InteractionHistoryEntry) {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            val current = decodeInteractionHistory(secureInteractionHistory(email))
            val updated = (listOf(entry) + current).distinct().take(200)
            secureSetInteractionHistory(email, encodeInteractionHistory(updated))
            bumpSensitiveDataRevision(prefs)
        }
    }

    override suspend fun deleteHistoryItem(entry: InteractionHistoryEntry) {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            val entryKey = "${entry.title}||${entry.category}"
            val updated = decodeInteractionHistory(secureInteractionHistory(email))
                .filter { "${it.title}||${it.category}" != entryKey }
            secureSetInteractionHistory(email, encodeInteractionHistory(updated))
            bumpSensitiveDataRevision(prefs)
        }
    }

    override suspend fun saveHistoryItem(entry: InteractionHistoryEntry) {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            val current = decodeInteractionHistory(secureSavedHistory(email))
            val entryKey = "${entry.title}||${entry.category}"
            if (current.none { "${it.title}||${it.category}" == entryKey }) {
                secureSetSavedHistory(email, encodeInteractionHistory(listOf(entry) + current))
                bumpSensitiveDataRevision(prefs)
            }
        }
    }

    override suspend fun unsaveHistoryItem(entry: InteractionHistoryEntry) {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            val entryKey = "${entry.title}||${entry.category}"
            val updated = decodeInteractionHistory(secureSavedHistory(email))
                .filter { "${it.title}||${it.category}" != entryKey }
            secureSetSavedHistory(email, encodeInteractionHistory(updated))
            bumpSensitiveDataRevision(prefs)
        }
    }

    override suspend fun addChatMessage(message: ChatMessageEntry) {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            val current = decodeChatMessages(secureChatHistory(email))
            secureSetChatHistory(email, encodeChatMessages((current + message).takeLast(300)))
            bumpSensitiveDataRevision(prefs)
        }
    }

    override suspend fun clearChatMessages() {
        dataStore.edit { prefs ->
            val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return@edit
            secureSetChatHistory(email, "")
            bumpSensitiveDataRevision(prefs)
        }
    }

    private fun secureSetCredentials(
        normalizedEmail: String,
        passwordHash: String,
        passwordSalt: String,
        iterations: Int,
        verified: Boolean
    ) {
        secureCredentials.edit()
            .putString(secureCredentialKey(normalizedEmail, "password_hash"), passwordHash)
            .putString(secureCredentialKey(normalizedEmail, "password_salt"), passwordSalt)
            .putInt(secureCredentialKey(normalizedEmail, "password_iterations"), iterations)
            .putBoolean(secureCredentialKey(normalizedEmail, "verified"), verified)
            .apply()
    }

    private fun secureSetPendingVerification(
        normalizedEmail: String,
        hash: String,
        salt: String,
        expiresAtEpochMs: Long
    ) {
        secureCredentials.edit()
            .putString(secureCredentialKey(normalizedEmail, "pending_verification_hash"), hash)
            .putString(secureCredentialKey(normalizedEmail, "pending_verification_salt"), salt)
            .putLong(secureCredentialKey(normalizedEmail, "pending_verification_expiry"), expiresAtEpochMs)
            .apply()
    }

    private fun secureSetVerified(normalizedEmail: String, verified: Boolean) {
        secureCredentials.edit()
            .putBoolean(secureCredentialKey(normalizedEmail, "verified"), verified)
            .apply()
    }

    private fun secureClearPendingVerification(normalizedEmail: String) {
        secureCredentials.edit()
            .remove(secureCredentialKey(normalizedEmail, "pending_verification_hash"))
            .remove(secureCredentialKey(normalizedEmail, "pending_verification_salt"))
            .remove(secureCredentialKey(normalizedEmail, "pending_verification_expiry"))
            .apply()
    }

    private fun secureClearCredentials(normalizedEmail: String) {
        secureCredentials.edit()
            .remove(secureCredentialKey(normalizedEmail, "password_hash"))
            .remove(secureCredentialKey(normalizedEmail, "password_salt"))
            .remove(secureCredentialKey(normalizedEmail, "password_iterations"))
            .remove(secureCredentialKey(normalizedEmail, "verified"))
            .apply()
    }

    private fun secureSetAccountProfile(
        normalizedEmail: String,
        displayName: String,
        firstName: String,
        lastName: String,
        birthDate: String?
    ) {
        secureCredentials.edit().apply {
            putString(secureCredentialKey(normalizedEmail, "profile_display_name"), displayName)
            if (firstName.isBlank()) remove(secureCredentialKey(normalizedEmail, "profile_first_name"))
            else putString(secureCredentialKey(normalizedEmail, "profile_first_name"), firstName)
            if (lastName.isBlank()) remove(secureCredentialKey(normalizedEmail, "profile_last_name"))
            else putString(secureCredentialKey(normalizedEmail, "profile_last_name"), lastName)
            if (birthDate.isNullOrBlank()) remove(secureCredentialKey(normalizedEmail, "profile_birth_date"))
            else putString(secureCredentialKey(normalizedEmail, "profile_birth_date"), birthDate)
        }.apply()
    }

    private fun secureAccountDisplayName(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "profile_display_name"), null)

    private fun secureAccountFirstName(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "profile_first_name"), null)

    private fun secureAccountLastName(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "profile_last_name"), null)

    private fun secureAccountBirthDate(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "profile_birth_date"), null)

    private fun secureSetSession(accessToken: String, refreshToken: String, expiresAtEpochMs: Long) {
        secureCredentials.edit()
            .putString(SECURE_SESSION_ACCESS_TOKEN, accessToken)
            .putString(SECURE_SESSION_REFRESH_TOKEN, refreshToken)
            .putLong(SECURE_SESSION_EXPIRES_AT, expiresAtEpochMs)
            .apply()
    }

    private fun secureSessionAccessToken(): String? =
        secureCredentials.getString(SECURE_SESSION_ACCESS_TOKEN, null)

    private fun clearSecureSession() {
        secureCredentials.edit()
            .remove(SECURE_SESSION_ACCESS_TOKEN)
            .remove(SECURE_SESSION_REFRESH_TOKEN)
            .remove(SECURE_SESSION_EXPIRES_AT)
            .apply()
    }

    private fun secureInteractionHistory(normalizedEmail: String): String =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "interaction_history"), "").orEmpty()

    private fun secureSetInteractionHistory(normalizedEmail: String, encoded: String) {
        secureCredentials.edit()
            .putString(secureCredentialKey(normalizedEmail, "interaction_history"), encoded)
            .apply()
    }

    private fun secureSavedHistory(normalizedEmail: String): String =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "saved_history"), "").orEmpty()

    private fun secureSetSavedHistory(normalizedEmail: String, encoded: String) {
        secureCredentials.edit()
            .putString(secureCredentialKey(normalizedEmail, "saved_history"), encoded)
            .apply()
    }

    private fun secureChatHistory(normalizedEmail: String): String =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "chat_history"), "").orEmpty()

    private fun secureSetChatHistory(normalizedEmail: String, encoded: String) {
        secureCredentials.edit()
            .putString(secureCredentialKey(normalizedEmail, "chat_history"), encoded)
            .apply()
    }

    private fun secureClearUserScopedData(normalizedEmail: String) {
        secureCredentials.edit()
            .remove(secureCredentialKey(normalizedEmail, "interaction_history"))
            .remove(secureCredentialKey(normalizedEmail, "saved_history"))
            .remove(secureCredentialKey(normalizedEmail, "chat_history"))
            .remove(secureCredentialKey(normalizedEmail, "profile_display_name"))
            .remove(secureCredentialKey(normalizedEmail, "profile_first_name"))
            .remove(secureCredentialKey(normalizedEmail, "profile_last_name"))
            .remove(secureCredentialKey(normalizedEmail, "profile_birth_date"))
            .apply()
    }

    private fun securePasswordHash(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "password_hash"), null)

    private fun securePasswordSalt(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "password_salt"), null)

    private fun securePasswordIterations(normalizedEmail: String): Int? =
        secureCredentials.takeIf { it.contains(secureCredentialKey(normalizedEmail, "password_iterations")) }
            ?.getInt(secureCredentialKey(normalizedEmail, "password_iterations"), PASSWORD_ITERATIONS)

    private fun secureVerified(normalizedEmail: String): Boolean? =
        secureCredentials.takeIf { it.contains(secureCredentialKey(normalizedEmail, "verified")) }
            ?.getBoolean(secureCredentialKey(normalizedEmail, "verified"), false)

    private fun securePendingVerificationHash(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "pending_verification_hash"), null)

    private fun securePendingVerificationSalt(normalizedEmail: String): String? =
        secureCredentials.getString(secureCredentialKey(normalizedEmail, "pending_verification_salt"), null)

    private fun securePendingVerificationExpiry(normalizedEmail: String): Long? =
        secureCredentials.takeIf { it.contains(secureCredentialKey(normalizedEmail, "pending_verification_expiry")) }
            ?.getLong(secureCredentialKey(normalizedEmail, "pending_verification_expiry"), 0L)

    private fun secureCredentialKey(normalizedEmail: String, field: String): String =
        "account_${safeAccountSuffix(normalizedEmail)}_$field"

    private fun clearSensitiveKeysForAccount(prefs: MutablePreferences, normalizedEmail: String) {
        prefs.remove(accountPasswordHashKey(normalizedEmail))
        prefs.remove(accountPasswordSaltKey(normalizedEmail))
        prefs.remove(accountPasswordIterationsKey(normalizedEmail))
        prefs.remove(accountVerifiedKey(normalizedEmail))
        prefs.remove(pendingVerificationHashKey(normalizedEmail))
        prefs.remove(pendingVerificationSaltKey(normalizedEmail))
        prefs.remove(pendingVerificationExpiryKey(normalizedEmail))
        prefs.remove(Keys.AccountPasswordHash)
        prefs.remove(Keys.AccountPasswordSalt)
        prefs.remove(Keys.AccountPasswordIterations)
        prefs.remove(Keys.AccountVerified)
        prefs.remove(Keys.PendingVerificationHash)
        prefs.remove(Keys.PendingVerificationSalt)
        prefs.remove(Keys.PendingVerificationExpiryEpochMs)
    }

    private object Keys {
        val AudioAutoplay = booleanPreferencesKey("audio_autoplay")
        val OfflineMode = booleanPreferencesKey("offline_mode")
        val ScannerDebugEnabled = booleanPreferencesKey("scanner_debug_enabled")
        val DarkThemeEnabled = booleanPreferencesKey("dark_theme_enabled")
        val NotificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val AnalyticsEnabled = booleanPreferencesKey("analytics_enabled")
        val AccessMode = stringPreferencesKey("access_mode")
        val AccountDisplayName = stringPreferencesKey("account_display_name")
        val AccountBirthDate = stringPreferencesKey("account_birth_date")
        val AccountFirstName = stringPreferencesKey("account_first_name")
        val AccountLastName = stringPreferencesKey("account_last_name")
        val AccountUsername = stringPreferencesKey("account_username")
        val AccountPasswordHash = stringPreferencesKey("account_password_hash")
        val AccountPasswordSalt = stringPreferencesKey("account_password_salt")
        val AccountPasswordIterations = intPreferencesKey("account_password_iterations")
        val AccountVerified = booleanPreferencesKey("account_verified")
        val PendingVerificationHash = stringPreferencesKey("pending_verification_hash")
        val PendingVerificationSalt = stringPreferencesKey("pending_verification_salt")
        val PendingVerificationExpiryEpochMs = longPreferencesKey("pending_verification_expiry_ms")
        val RegisterAttemptCount = intPreferencesKey("register_attempt_count")
        val RegisterAttemptWindowStartEpochMs = longPreferencesKey("register_attempt_window_start_ms")
        val RegisterBlockedUntilEpochMs = longPreferencesKey("register_blocked_until_ms")
        val LoginAttemptCount = intPreferencesKey("login_attempt_count")
        val LoginAttemptWindowStartEpochMs = longPreferencesKey("login_attempt_window_start_ms")
        val LoginBlockedUntilEpochMs = longPreferencesKey("login_blocked_until_ms")
        val SensitiveDataRevision = longPreferencesKey("sensitive_data_revision")
    }

    private fun trackRegisterFailure(prefs: MutablePreferences, now: Long) {
        val windowStart = prefs[Keys.RegisterAttemptWindowStartEpochMs] ?: 0L
        val existingCount = prefs[Keys.RegisterAttemptCount] ?: 0
        val inWindow = now - windowStart <= REGISTER_ATTEMPT_WINDOW_MS
        val count = if (inWindow) existingCount + 1 else 1
        prefs[Keys.RegisterAttemptCount] = count
        prefs[Keys.RegisterAttemptWindowStartEpochMs] = if (inWindow) windowStart else now
        if (count >= MAX_REGISTER_ATTEMPTS) {
            prefs[Keys.RegisterBlockedUntilEpochMs] = now + REGISTER_BLOCK_MS
            prefs[Keys.RegisterAttemptCount] = 0
            prefs[Keys.RegisterAttemptWindowStartEpochMs] = 0L
        }
    }

    private fun trackLoginFailure(prefs: MutablePreferences, now: Long) {
        val windowStart = prefs[Keys.LoginAttemptWindowStartEpochMs] ?: 0L
        val existingCount = prefs[Keys.LoginAttemptCount] ?: 0
        val inWindow = now - windowStart <= LOGIN_ATTEMPT_WINDOW_MS
        val count = if (inWindow) existingCount + 1 else 1
        prefs[Keys.LoginAttemptCount] = count
        prefs[Keys.LoginAttemptWindowStartEpochMs] = if (inWindow) windowStart else now
        if (count >= MAX_LOGIN_ATTEMPTS) {
            prefs[Keys.LoginBlockedUntilEpochMs] = now + LOGIN_BLOCK_MS
            prefs[Keys.LoginAttemptCount] = 0
            prefs[Keys.LoginAttemptWindowStartEpochMs] = 0L
        }
    }

    private fun resetLoginFailures(prefs: MutablePreferences) {
        prefs[Keys.LoginAttemptCount] = 0
        prefs[Keys.LoginAttemptWindowStartEpochMs] = 0L
        prefs[Keys.LoginBlockedUntilEpochMs] = 0L
    }

    private fun bumpSensitiveDataRevision(prefs: MutablePreferences) {
        prefs[Keys.SensitiveDataRevision] = (prefs[Keys.SensitiveDataRevision] ?: 0L) + 1L
    }

    private fun pbkdf2(raw: String, salt: ByteArray, iterations: Int = PASSWORD_ITERATIONS): ByteArray {
        val spec = PBEKeySpec(raw.toCharArray(), salt, iterations, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private fun base64(value: ByteArray): String = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun base64Decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)

    private fun migrateLegacyCurrentAccount(prefs: MutablePreferences) {
        val email = prefs[Keys.AccountUsername]?.let(LocalAuthRules::normalizeEmail) ?: return
        if (securePasswordHash(email).isNullOrBlank()) {
            val migratedHash = prefs[accountPasswordHashKey(email)] ?: prefs[Keys.AccountPasswordHash]
            val migratedSalt = prefs[accountPasswordSaltKey(email)] ?: prefs[Keys.AccountPasswordSalt]
            val migratedIterations = prefs[accountPasswordIterationsKey(email)]
                ?: prefs[Keys.AccountPasswordIterations]
                ?: PASSWORD_ITERATIONS
            val migratedVerified = prefs[accountVerifiedKey(email)] ?: prefs[Keys.AccountVerified] ?: false
            if (!migratedHash.isNullOrBlank() && !migratedSalt.isNullOrBlank()) {
                secureSetCredentials(
                    normalizedEmail = email,
                    passwordHash = migratedHash,
                    passwordSalt = migratedSalt,
                    iterations = migratedIterations,
                    verified = migratedVerified
                )
            }
        }
        if (securePendingVerificationHash(email).isNullOrBlank()) {
            val pendingHash = prefs[pendingVerificationHashKey(email)] ?: prefs[Keys.PendingVerificationHash]
            val pendingSalt = prefs[pendingVerificationSaltKey(email)] ?: prefs[Keys.PendingVerificationSalt]
            val pendingExpiry = prefs[pendingVerificationExpiryKey(email)] ?: prefs[Keys.PendingVerificationExpiryEpochMs] ?: 0L
            if (!pendingHash.isNullOrBlank() && !pendingSalt.isNullOrBlank() && pendingExpiry > 0L) {
                secureSetPendingVerification(
                    normalizedEmail = email,
                    hash = pendingHash,
                    salt = pendingSalt,
                    expiresAtEpochMs = pendingExpiry
                )
            }
        }

        if (secureAccountDisplayName(email).isNullOrBlank()) {
            val displayName = prefs[accountDisplayNameKey(email)]
                ?: prefs[Keys.AccountDisplayName]
                ?: email.substringBefore("@")
            val firstName = prefs[accountFirstNameKey(email)] ?: prefs[Keys.AccountFirstName].orEmpty()
            val lastName = prefs[accountLastNameKey(email)] ?: prefs[Keys.AccountLastName].orEmpty()
            val birthDate = prefs[accountBirthDateKey(email)] ?: prefs[Keys.AccountBirthDate]
            secureSetAccountProfile(
                normalizedEmail = email,
                displayName = displayName,
                firstName = firstName,
                lastName = lastName,
                birthDate = birthDate
            )
        }

        if (secureInteractionHistory(email).isBlank()) {
            prefs[historyKeyFor(email)]?.takeIf { it.isNotBlank() }?.let {
                secureSetInteractionHistory(email, it)
            }
        }
        if (secureSavedHistory(email).isBlank()) {
            prefs[savedKeyFor(email)]?.takeIf { it.isNotBlank() }?.let {
                secureSetSavedHistory(email, it)
            }
        }
        if (secureChatHistory(email).isBlank()) {
            prefs[chatKeyFor(email)]?.takeIf { it.isNotBlank() }?.let {
                secureSetChatHistory(email, it)
            }
        }

        clearSensitiveKeysForAccount(prefs, email)
        prefs.remove(accountDisplayNameKey(email))
        prefs.remove(accountFirstNameKey(email))
        prefs.remove(accountLastNameKey(email))
        prefs.remove(accountBirthDateKey(email))
        prefs.remove(historyKeyFor(email))
        prefs.remove(savedKeyFor(email))
        prefs.remove(chatKeyFor(email))
        prefs.remove(Keys.AccountDisplayName)
        prefs.remove(Keys.AccountFirstName)
        prefs.remove(Keys.AccountLastName)
        prefs.remove(Keys.AccountBirthDate)
    }

    private fun writeCurrentAccountSnapshot(
        prefs: MutablePreferences,
        email: String,
        displayName: String,
        firstName: String,
        lastName: String,
        birthDate: String?
    ) {
        prefs[Keys.AccessMode] = AccessMode.Account.name
        prefs[Keys.AccountUsername] = email
        prefs.remove(Keys.AccountDisplayName)
        prefs.remove(Keys.AccountFirstName)
        prefs.remove(Keys.AccountLastName)
        prefs.remove(Keys.AccountBirthDate)
        secureSetAccountProfile(email, displayName, firstName, lastName, birthDate)
        clearSensitiveKeysForAccount(prefs, email)
    }

    private fun restoreCurrentAccountSnapshot(prefs: MutablePreferences, email: String) {
        val fallbackDisplayName = prefs[accountDisplayNameKey(email)] ?: email.substringBefore("@")
        val fallbackFirstName = prefs[accountFirstNameKey(email)].orEmpty()
        val fallbackLastName = prefs[accountLastNameKey(email)].orEmpty()
        val fallbackBirthDate = prefs[accountBirthDateKey(email)]
        writeCurrentAccountSnapshot(
            prefs = prefs,
            email = email,
            displayName = secureAccountDisplayName(email) ?: fallbackDisplayName,
            firstName = secureAccountFirstName(email) ?: fallbackFirstName,
            lastName = secureAccountLastName(email) ?: fallbackLastName,
            birthDate = secureAccountBirthDate(email) ?: fallbackBirthDate
        )
    }

    private fun writeAccountProfile(
        prefs: MutablePreferences,
        email: String,
        displayName: String,
        firstName: String,
        lastName: String,
        birthDate: String?
    ) {
        secureSetAccountProfile(email, displayName, firstName, lastName, birthDate)
        prefs.remove(accountDisplayNameKey(email))
        prefs.remove(accountFirstNameKey(email))
        prefs.remove(accountLastNameKey(email))
        prefs.remove(accountBirthDateKey(email))
    }

    private fun moveAccountCredentials(
        fromEmail: String,
        toEmail: String
    ) {
        val fromHash = securePasswordHash(fromEmail)
        val fromSalt = securePasswordSalt(fromEmail)
        val fromIterations = securePasswordIterations(fromEmail)
        val fromVerified = secureVerified(fromEmail)
        if (!fromHash.isNullOrBlank() && !fromSalt.isNullOrBlank()) {
            secureSetCredentials(
                normalizedEmail = toEmail,
                passwordHash = fromHash,
                passwordSalt = fromSalt,
                iterations = fromIterations ?: PASSWORD_ITERATIONS,
                verified = fromVerified ?: false
            )
            secureClearCredentials(fromEmail)
        }

        val pendingHash = securePendingVerificationHash(fromEmail)
        val pendingSalt = securePendingVerificationSalt(fromEmail)
        val pendingExpiry = securePendingVerificationExpiry(fromEmail)
        if (!pendingHash.isNullOrBlank() && !pendingSalt.isNullOrBlank() && (pendingExpiry ?: 0L) > 0L) {
            secureSetPendingVerification(
                normalizedEmail = toEmail,
                hash = pendingHash,
                salt = pendingSalt,
                expiresAtEpochMs = pendingExpiry ?: 0L
            )
            secureClearPendingVerification(fromEmail)
        }

        secureAccountDisplayName(fromEmail)?.let { displayName ->
            secureSetAccountProfile(
                normalizedEmail = toEmail,
                displayName = displayName,
                firstName = secureAccountFirstName(fromEmail).orEmpty(),
                lastName = secureAccountLastName(fromEmail).orEmpty(),
                birthDate = secureAccountBirthDate(fromEmail)
            )
        }
        if (secureInteractionHistory(fromEmail).isNotBlank()) {
            secureSetInteractionHistory(toEmail, secureInteractionHistory(fromEmail))
        }
        if (secureSavedHistory(fromEmail).isNotBlank()) {
            secureSetSavedHistory(toEmail, secureSavedHistory(fromEmail))
        }
        if (secureChatHistory(fromEmail).isNotBlank()) {
            secureSetChatHistory(toEmail, secureChatHistory(fromEmail))
        }
        secureClearUserScopedData(fromEmail)
    }

    private fun moveUserScopedData(
        prefs: MutablePreferences,
        fromEmail: String,
        toEmail: String
    ) {
        moveStringPreference(prefs, historyKeyFor(fromEmail), historyKeyFor(toEmail))
        moveStringPreference(prefs, savedKeyFor(fromEmail), savedKeyFor(toEmail))
        moveStringPreference(prefs, chatKeyFor(fromEmail), chatKeyFor(toEmail))
    }

    private fun moveStringPreference(
        prefs: MutablePreferences,
        from: Preferences.Key<String>,
        to: Preferences.Key<String>
    ) {
        prefs[from]?.let { value ->
            if (prefs[to].isNullOrBlank()) prefs[to] = value
            prefs.remove(from)
        }
    }

    private fun moveIntPreference(
        prefs: MutablePreferences,
        from: Preferences.Key<Int>,
        to: Preferences.Key<Int>
    ) {
        prefs[from]?.let { value ->
            if (prefs[to] == null) prefs[to] = value
            prefs.remove(from)
        }
    }

    private fun moveLongPreference(
        prefs: MutablePreferences,
        from: Preferences.Key<Long>,
        to: Preferences.Key<Long>
    ) {
        prefs[from]?.let { value ->
            if (prefs[to] == null) prefs[to] = value
            prefs.remove(from)
        }
    }

    private fun moveBooleanPreference(
        prefs: MutablePreferences,
        from: Preferences.Key<Boolean>,
        to: Preferences.Key<Boolean>
    ) {
        prefs[from]?.let { value ->
            if (prefs[to] == null) prefs[to] = value
            prefs.remove(from)
        }
    }

    private fun accountPasswordHashKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "password_hash")

    private fun accountPasswordSaltKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "password_salt")

    private fun accountPasswordIterationsKey(normalizedEmail: String): Preferences.Key<Int> =
        accountIntKey(normalizedEmail, "password_iterations")

    private fun accountVerifiedKey(normalizedEmail: String): Preferences.Key<Boolean> =
        accountBooleanKey(normalizedEmail, "verified")

    private fun pendingVerificationHashKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "pending_verification_hash")

    private fun pendingVerificationSaltKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "pending_verification_salt")

    private fun pendingVerificationExpiryKey(normalizedEmail: String): Preferences.Key<Long> =
        accountLongKey(normalizedEmail, "pending_verification_expiry")

    private fun accountDisplayNameKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "display_name")

    private fun accountFirstNameKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "first_name")

    private fun accountLastNameKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "last_name")

    private fun accountBirthDateKey(normalizedEmail: String): Preferences.Key<String> =
        accountStringKey(normalizedEmail, "birth_date")

    private fun accountStringKey(normalizedEmail: String, field: String): Preferences.Key<String> =
        stringPreferencesKey("account_${safeAccountSuffix(normalizedEmail)}_$field")

    private fun accountIntKey(normalizedEmail: String, field: String): Preferences.Key<Int> =
        intPreferencesKey("account_${safeAccountSuffix(normalizedEmail)}_$field")

    private fun accountLongKey(normalizedEmail: String, field: String): Preferences.Key<Long> =
        longPreferencesKey("account_${safeAccountSuffix(normalizedEmail)}_$field")

    private fun accountBooleanKey(normalizedEmail: String, field: String): Preferences.Key<Boolean> =
        booleanPreferencesKey("account_${safeAccountSuffix(normalizedEmail)}_$field")

    private fun historyKeyFor(normalizedEmail: String): Preferences.Key<String> {
        val safeSuffix = safeAccountSuffix(normalizedEmail)
        return stringPreferencesKey("interaction_history_$safeSuffix")
    }

    private fun savedKeyFor(normalizedEmail: String): Preferences.Key<String> {
        val safeSuffix = safeAccountSuffix(normalizedEmail)
        return stringPreferencesKey("saved_history_$safeSuffix")
    }

    private fun chatKeyFor(normalizedEmail: String): Preferences.Key<String> {
        val safeSuffix = safeAccountSuffix(normalizedEmail)
        return stringPreferencesKey("chat_history_$safeSuffix")
    }

    private fun safeAccountSuffix(normalizedEmail: String): String =
        normalizedEmail
            .map { if (it.isLetterOrDigit()) it else '_' }
            .joinToString("")

    private fun encodeInteractionHistory(entries: List<InteractionHistoryEntry>): String =
        entries.joinToString(separator = "\n") { entry ->
            listOf(entry.title, entry.category, entry.timeLabel).joinToString("||") { field ->
                field
                    .replace("\\", "\\\\")
                    .replace("|", "\\p")
                    .replace("\n", " ")
                    .trim()
            }
        }

    private fun decodeInteractionHistory(raw: String): List<InteractionHistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return raw
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split("||")
                if (parts.size < 3) return@mapNotNull null
                InteractionHistoryEntry(
                    title = parts[0].replace("\\p", "|").replace("\\\\", "\\"),
                    category = parts[1].replace("\\p", "|").replace("\\\\", "\\"),
                    timeLabel = parts[2].replace("\\p", "|").replace("\\\\", "\\")
                )
            }
            .toList()
    }

    private fun encodeChatMessages(messages: List<ChatMessageEntry>): String =
        messages.joinToString(separator = "\n") { message ->
            listOf(
                if (message.fromUser) "u" else "a",
                message.timestampEpochMs.toString(),
                message.body
            ).joinToString("||") { field ->
                field
                    .replace("\\", "\\\\")
                    .replace("|", "\\p")
                    .replace("\n", "\\n")
                    .trim()
            }
        }

    private fun decodeChatMessages(raw: String): List<ChatMessageEntry> {
        if (raw.isBlank()) return emptyList()
        return raw
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split("||")
                if (parts.size < 3) return@mapNotNull null
                ChatMessageEntry(
                    fromUser = parts[0] == "u",
                    timestampEpochMs = parts[1].toLongOrNull() ?: 0L,
                    body = parts.drop(2).joinToString("||")
                        .replace("\\n", "\n")
                        .replace("\\p", "|")
                        .replace("\\\\", "\\")
                )
            }
            .toList()
    }

    private companion object {
        const val SECURE_CREDENTIALS_STORE = "heritage_secure_credentials"
        const val SECURE_SESSION_ACCESS_TOKEN = "remote_session_access_token"
        const val SECURE_SESSION_REFRESH_TOKEN = "remote_session_refresh_token"
        const val SECURE_SESSION_EXPIRES_AT = "remote_session_expires_at"
        const val PASSWORD_ITERATIONS = 120_000
        const val VERIFICATION_TOKEN_TTL_MS = 15 * 60 * 1000L
        const val REGISTER_ATTEMPT_WINDOW_MS = 5 * 60 * 1000L
        const val REGISTER_BLOCK_MS = 60 * 1000L
        const val MAX_REGISTER_ATTEMPTS = 5
        const val LOGIN_ATTEMPT_WINDOW_MS = 5 * 60 * 1000L
        const val LOGIN_BLOCK_MS = 60 * 1000L
        const val MAX_LOGIN_ATTEMPTS = 5
    }

    private suspend fun persistRemoteSession(session: com.heritage.data.content.auth.RemoteAuthSession) {
        secureSetSession(
            accessToken = session.accessToken,
            refreshToken = session.refreshToken,
            expiresAtEpochMs = session.expiresAtEpochMs
        )
        dataStore.edit { prefs ->
            writeCurrentAccountSnapshot(
                prefs = prefs,
                email = LocalAuthRules.normalizeEmail(session.accountEmail),
                displayName = session.accountDisplayName,
                firstName = session.accountFirstName.orEmpty(),
                lastName = session.accountLastName.orEmpty(),
                birthDate = session.accountBirthDate
            )
        }
    }
}
