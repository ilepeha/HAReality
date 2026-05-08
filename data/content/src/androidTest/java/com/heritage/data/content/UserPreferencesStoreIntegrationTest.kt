package com.heritage.data.content

import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesStoreIntegrationTest {
    private lateinit var appContext: Context

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        clearBackingStores()
    }

    @After
    fun tearDown() {
        clearBackingStores()
    }

    @Test
    fun logoutClearsActiveSessionScopedData() = runBlocking {
        val store = UserPreferencesStore(appContext)
        val registration = store.register(
            username = "qa_session@example.com",
            password = "StrongPass1!",
            firstName = "QA",
            lastName = "Session",
            birthDate = "1990-05-21"
        )
        assertTrue(registration is AuthResult.VerificationRequired)

        store.addInteractionHistoryEntry(
            InteractionHistoryEntry(
                title = "Mona Lisa",
                category = "Painting",
                timeLabel = "now"
            )
        )
        store.addChatMessage(
            ChatMessageEntry(
                fromUser = true,
                body = "hello",
                timestampEpochMs = 1_700_000_000_000L
            )
        )

        assertEquals(1, store.interactionHistory.first().size)
        assertEquals(1, store.chatMessages.first().size)

        store.logout()

        assertTrue(store.interactionHistory.first().isEmpty())
        assertTrue(store.chatMessages.first().isEmpty())
        assertEquals(null, store.currentAccountEmail())
    }

    @Test
    fun registeringSecondAccountDoesNotReuseFirstAccountHistory() = runBlocking {
        val store = UserPreferencesStore(appContext)
        val firstRegistration = store.register(
            username = "qa_first@example.com",
            password = "StrongPass1!",
            firstName = "First",
            lastName = "User",
            birthDate = "1990-05-21"
        )
        assertTrue(firstRegistration is AuthResult.VerificationRequired)
        store.addInteractionHistoryEntry(
            InteractionHistoryEntry(
                title = "First account place",
                category = "Building",
                timeLabel = "t1"
            )
        )
        assertEquals(1, store.interactionHistory.first().size)

        val secondRegistration = store.register(
            username = "qa_second@example.com",
            password = "StrongPass1!",
            firstName = "Second",
            lastName = "User",
            birthDate = "1991-05-21"
        )
        assertTrue(secondRegistration is AuthResult.VerificationRequired)

        val secondHistory = store.interactionHistory.first()
        assertTrue(secondHistory.isEmpty())
    }

    private fun clearBackingStores() {
        appContext.getSharedPreferences("heritage_secure_credentials", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val dataStoreFile = appContext.preferencesDataStoreFile("heritage_preferences")
        safeDelete(dataStoreFile)
        safeDelete(File("${dataStoreFile.path}.bak"))
    }

    private fun safeDelete(file: File) {
        if (file.exists()) {
            file.delete()
        }
    }
}
