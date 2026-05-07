package com.heritage.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObjectInfoResolverTest {
    @Test
    fun mapsHeritageLabelsToActionableCategories() {
        assertEquals("Painting", ObjectInfoResolver.resolveObjectInfo("mural artwork").title)
        assertEquals("Building", ObjectInfoResolver.resolveObjectInfo("cathedral tower").title)
        assertEquals("Plaque", ObjectInfoResolver.resolveObjectInfo("bronze plaque").title)
    }

    @Test
    fun personLabelsStayPrivacyScoped() {
        val info = ObjectInfoResolver.resolveObjectInfo("person")

        assertEquals("Person detected", info.title)
        assertEquals("Privacy", info.category)
        assertTrue(info.shortDescription.contains("does not identify", ignoreCase = true))
    }
}
