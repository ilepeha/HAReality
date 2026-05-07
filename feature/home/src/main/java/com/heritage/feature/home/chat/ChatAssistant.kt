package com.heritage.feature.home.chat

internal enum class ChatReplySource {
    LOCAL,
    FALLBACK
}

internal data class AssistantReply(
    val text: String,
    val source: ChatReplySource
)

private enum class LocalIntent {
    CAMERA_AR,
    WHAT_CAN_SCAN,
    NEARBY_PLACES,
    LANDMARK_CATALOG,
    INTERACTION_HISTORY,
    ACCOUNT_HELP,
    PASSWORD_HELP,
    APP_SETTINGS,
    PERMISSIONS,
    LOGIN_REGISTRATION,
    ABOUT_APP,
}

private fun getTargetScopedAiUnavailableMessage(): String =
    "I can help with app features, scanning, nearby places, and history. Target-scoped AI answers are available only after an authored target has been resolved."

private fun genericUnknownFallback(): String =
    "I can help with deterministic scanning, nearby places, app settings, account questions, and your scan history. " +
        "Try asking something like: 'What can I scan?' or 'How do I use the camera?'"

private fun normalizeForMatching(message: String): String =
    message.lowercase().replace(Regex("\\s+"), " ").trim()

private fun containsAny(norm: String, vararg phrases: String): Boolean =
    phrases.any { norm.contains(it) }

private fun detectLocalIntent(raw: String): LocalIntent? {
    val norm = normalizeForMatching(raw)

    when {
        containsAny(norm, "password", "change password", "reset password", "new password") ||
            containsAny(norm, "пароль", "сменить пароль") -> return LocalIntent.PASSWORD_HELP

        containsAny(
            norm,
            "login",
            "sign in",
            "signin",
            "register",
            "registration",
            "create account",
            "create an account",
            "email username"
        ) || containsAny(norm, "вход", "регистрация", "аккаунт создать", "авторизац") ->
            return LocalIntent.LOGIN_REGISTRATION

        containsAny(norm, "permission", "permissions", "camera permission", "location permission", "photos permission", "notification permission") ||
            containsAny(norm, "разрешен", "доступ к камере", "геолокац") ->
            return LocalIntent.PERMISSIONS

        containsAny(
            norm,
            "app settings",
            "gear",
            "notifications",
            "notification",
            "theme",
            "dark mode",
            "light mode",
            "language",
            "language preference"
        ) || (norm.contains("settings") && !norm.contains("account")) ||
            containsAny(norm, "настройки приложения", "темная тема") ->
            return LocalIntent.APP_SETTINGS

        containsAny(
            norm,
            "personal information",
            "date of birth",
            "birthday",
            "first name",
            "last name",
            "my email",
            "email",
            "name",
            "profile",
            "account "
        ) || containsAny(norm, "личные данные", "профиль", "имя ") ->
            return LocalIntent.ACCOUNT_HELP

        containsAny(norm, "interaction history", "previous scans", "scanned objects", "where are my scans", "my scans") ||
            containsAny(norm, "история сканирован", "историю взаимодействи") ->
            return LocalIntent.INTERACTION_HISTORY

        containsAny(norm, "landmark catalog", "world landmarks", "iconic places", "explore iconic", "catalog", "browse landmark") ||
            containsAny(norm, "каталог достопримечательност") ->
            return LocalIntent.LANDMARK_CATALOG

        containsAny(norm, "nearby", "places nearby", "near me", "view map", "landmarks nearby", "map ") ||
            containsAny(norm, "рядом", "рядом со мной", "карта", "на карте") ->
            return LocalIntent.NEARBY_PLACES

        containsAny(norm, "what can i scan", "objects", "monuments", "paintings", " qr", " qr code") ||
            containsAny(norm, "что можно сканировать", "монумент") ->
            return LocalIntent.WHAT_CAN_SCAN

        containsAny(norm, "camera", "open camera", "ar ", "augmented reality", "scanner", "how to scan", "scan ") ||
            containsAny(norm, "камера", "режим дополненной", "сканировать", "сканер") ->
            return LocalIntent.CAMERA_AR

        containsAny(norm, "history in areality", "what is this app", "about this app", "how does this app work") ||
            containsAny(norm, "что за приложени", "о приложени") ->
            return LocalIntent.ABOUT_APP
    }

    if (norm == "history") {
        return LocalIntent.INTERACTION_HISTORY
    }

    return null
}

private fun getLocalTemplate(intent: LocalIntent): String = when (intent) {
    LocalIntent.CAMERA_AR ->
        "Use the Camera tab to start deterministic scanning. QR codes open authored scenes, curated paintings use Augmented Images, and outdoor sites use authored AR rules with manual fallback."

    LocalIntent.WHAT_CAN_SCAN ->
        "You can scan authored QR codes, curated Augmented Image targets, and explicitly authored AR sites. " +
            "The app does not use generic building or monument recognition for target resolution."

    LocalIntent.NEARBY_PLACES ->
        "Open the Places nearby section on the Home screen to preview landmarks around your current location. " +
            "You can tap the map to open a full-screen view, change the search radius, and explore nearby markers."

    LocalIntent.LANDMARK_CATALOG ->
        "The Explore iconic places section shows a curated catalog of famous landmarks. Tap the section or View all to browse the full landmark catalog with images, names, locations, and short descriptions."

    LocalIntent.INTERACTION_HISTORY ->
        "Your Interaction History stores previously scanned objects and places. Open the History tab to revisit monuments, buildings, paintings, QR codes, and other items you scanned."

    LocalIntent.ACCOUNT_HELP ->
        "Open the Account tab to manage your personal information, including email, first name, last name, and date of birth. " +
            "You can also change your password and log out there."

    LocalIntent.PASSWORD_HELP ->
        "You can change your password from Account Settings. Go to the Account tab, find the Security section, enter your current password, new password, and confirm the new password."

    LocalIntent.APP_SETTINGS ->
        "Open App Settings using the gear icon. There you can manage theme, notifications, language, camera settings, privacy, and other app-level preferences."

    LocalIntent.PERMISSIONS ->
        "Some features need permissions. Camera access is used for AR scanning, location is used for nearby places, and photo access can support image-based features. " +
            "You can manage permissions in App Settings or your device settings."

    LocalIntent.LOGIN_REGISTRATION ->
        "To create an account, tap Create account on the authentication screen. Your email is used as your username. " +
            "First name, last name, and date of birth can be added during registration or later in Account Settings."

    LocalIntent.ABOUT_APP ->
        "History in AReality helps you explore authored heritage stories through deterministic scanning and augmented reality. " +
            "AI is kept as a target-scoped enrichment layer after a target has already been resolved."
}

internal suspend fun generateAssistantResponse(userMessage: String): AssistantReply {
    return runCatching { generateAssistantResponseImpl(userMessage) }.getOrElse {
        AssistantReply(genericUnknownFallback(), ChatReplySource.FALLBACK)
    }
}

private suspend fun generateAssistantResponseImpl(userMessage: String): AssistantReply {
    val trimmed = userMessage.trim()
    if (trimmed.isEmpty()) return AssistantReply(genericUnknownFallback(), ChatReplySource.FALLBACK)

    detectLocalIntent(trimmed)?.let { intent ->
        return AssistantReply(getLocalTemplate(intent), ChatReplySource.LOCAL)
    }

    return AssistantReply(getTargetScopedAiUnavailableMessage(), ChatReplySource.FALLBACK)
}
