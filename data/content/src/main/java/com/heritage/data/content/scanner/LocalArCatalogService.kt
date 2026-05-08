package com.heritage.data.content.scanner

import com.heritage.core.model.ArCatalogCategory
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ArModelAvailability
import com.heritage.core.model.ArModelFormat
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalArCatalogService @Inject constructor() : ArCatalogService {
    override suspend fun getArCatalogItems(): List<ArCatalogItem> = AR_CATALOG_ITEMS

    override suspend fun getArCatalogItemById(id: String): ArCatalogItem? =
        AR_CATALOG_ITEMS.firstOrNull { it.id == id }

    override fun validateArCatalogItem(item: ArCatalogItem): Boolean =
        item.id.isNotBlank() &&
            item.name.isNotBlank() &&
            item.description.isNotBlank() &&
            (
                !item.isModelAvailable ||
                    !item.modelUrl.isNullOrBlank() ||
                    !item.localModelAsset.isNullOrBlank() ||
                    !item.inAppModelUrl.isNullOrBlank()
                )

    private companion object {
        val AR_CATALOG_ITEMS = listOf(
            ArCatalogItem(
                id = "the_kiss_relief",
                name = "The Kiss AR Relief",
                location = "Vienna, Austria",
                description = "An in-app AR relief inspired by Gustav Klimt's The Kiss for curated placement experiences.",
                modelUrl = null,
                arModelUrl = null,
                inAppModelUrl = null,
                localModelAsset = "ar/models/the_kiss_relief.obj",
                androidSceneViewerUrl = null,
                format = ArModelFormat.Obj,
                category = ArCatalogCategory.Artifact,
                availability = ArModelAvailability.Available,
                sourceUrl = "https://en.wikipedia.org/wiki/The_Kiss_(Klimt)",
                isModelAvailable = true,
                supportsAR = false,
                inAppModelScale = 1.0f,
                inAppModelAvailable = true,
                attribution = "Bundled curated mesh inspired by Gustav Klimt's The Kiss",
                license = "Bundled curated asset"
            ),
            ArCatalogItem(
                id = "eiffel_tower",
                name = "Eiffel Tower",
                location = "Paris, France",
                description = "A world-famous iron tower and symbol of Paris.",
                modelUrl = null,
                androidSceneViewerUrl = null,
                format = null,
                category = ArCatalogCategory.Landmark,
                availability = ArModelAvailability.Unavailable,
                sourceUrl = "https://en.wikipedia.org/wiki/Eiffel_Tower",
                isModelAvailable = false,
                supportsAR = false,
                inAppModelAvailable = false,
                unavailableReason = "This model is pending curation and compliance review."
            ),
            ArCatalogItem(
                id = "colosseum",
                name = "Colosseum",
                location = "Rome, Italy",
                description = "Ancient Roman amphitheatre used for spectacles and public events.",
                modelUrl = null,
                androidSceneViewerUrl = null,
                format = null,
                category = ArCatalogCategory.Landmark,
                availability = ArModelAvailability.Unavailable,
                sourceUrl = "https://en.wikipedia.org/wiki/Colosseum",
                isModelAvailable = false,
                supportsAR = false,
                inAppModelAvailable = false,
                unavailableReason = "This model is pending curation and compliance review."
            ),
            ArCatalogItem(
                id = "taj_mahal",
                name = "Taj Mahal",
                location = "Agra, India",
                description = "A white marble mausoleum commissioned in the 17th century.",
                modelUrl = null,
                androidSceneViewerUrl = null,
                format = null,
                category = ArCatalogCategory.Landmark,
                availability = ArModelAvailability.Unavailable,
                sourceUrl = "https://en.wikipedia.org/wiki/Taj_Mahal",
                isModelAvailable = false,
                supportsAR = false,
                inAppModelAvailable = false,
                unavailableReason = "This model is pending curation and compliance review."
            ),
            ArCatalogItem(
                id = "pyramids_of_giza",
                name = "Pyramids of Giza",
                location = "Giza, Egypt",
                description = "Ancient pyramids from Egypt's Fourth Dynasty.",
                modelUrl = null,
                androidSceneViewerUrl = null,
                format = null,
                category = ArCatalogCategory.Landmark,
                availability = ArModelAvailability.Unavailable,
                sourceUrl = "https://en.wikipedia.org/wiki/Giza_pyramid_complex",
                isModelAvailable = false,
                supportsAR = false,
                inAppModelAvailable = false,
                unavailableReason = "This model is pending curation and compliance review."
            ),
            ArCatalogItem(
                id = "statue_of_liberty",
                name = "Statue of Liberty",
                location = "New York, USA",
                description = "Iconic neoclassical sculpture gifted by France to the United States.",
                modelUrl = null,
                androidSceneViewerUrl = null,
                format = null,
                category = ArCatalogCategory.Landmark,
                availability = ArModelAvailability.Unavailable,
                sourceUrl = "https://en.wikipedia.org/wiki/Statue_of_Liberty",
                isModelAvailable = false,
                supportsAR = false,
                inAppModelAvailable = false,
                unavailableReason = "This model is pending curation and compliance review."
            )
        )
    }
}
