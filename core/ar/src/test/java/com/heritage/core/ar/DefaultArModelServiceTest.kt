package com.heritage.core.ar

import com.heritage.core.model.ArCatalogCategory
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ArModelAvailability
import com.heritage.core.model.ArModelFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultArModelServiceTest {
    private val service = DefaultArModelService()

    @Test
    fun resolvesBundledLocalModelForInAppAr() {
        val result = service.resolveModel(
            item = baseItem(
                localModelAsset = "ar/models/the_kiss_relief.obj",
                format = ArModelFormat.Obj
            )
        )

        assertTrue(result is ArModelLoadResult.Available)
        val available = result as ArModelLoadResult.Available
        assertEquals(ArModelSource.LocalAsset("ar/models/the_kiss_relief.obj"), available.source)
    }

    @Test
    fun rejectsRemoteOnlyModelForInAppAr() {
        val result = service.resolveModel(
            item = baseItem(
                inAppModelUrl = "https://example.com/model.glb",
                localModelAsset = null,
                format = ArModelFormat.Glb
            )
        )

        assertTrue(result is ArModelLoadResult.Unavailable)
    }

    private fun baseItem(
        localModelAsset: String? = null,
        inAppModelUrl: String? = null,
        format: ArModelFormat? = null
    ) = ArCatalogItem(
        id = "model",
        name = "Model",
        description = "A test model.",
        localModelAsset = localModelAsset,
        inAppModelUrl = inAppModelUrl,
        format = format,
        category = ArCatalogCategory.Artifact,
        availability = ArModelAvailability.Available,
        isModelAvailable = true,
        inAppModelAvailable = true
    )
}
