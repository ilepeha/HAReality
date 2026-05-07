package com.heritage.feature.home

import com.heritage.feature.home.chat.ChatReplySource
import com.heritage.feature.home.chat.generateAssistantResponse
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAssistantTest {
    @Test
    fun knownAppIntentUsesLocalAssistant() = runTest {
        val reply = generateAssistantResponse("How do I use the camera?")

        assertEquals(ChatReplySource.LOCAL, reply.source)
        assertTrue(reply.text.contains("Camera tab"))
    }

    @Test
    fun unknownPromptDoesNotCallClientEmbeddedAiProvider() = runTest {
        val reply = generateAssistantResponse("Write a new story about an unresolved place")

        assertEquals(ChatReplySource.FALLBACK, reply.source)
        assertTrue(reply.text.contains("Target-scoped AI"))
    }
}
