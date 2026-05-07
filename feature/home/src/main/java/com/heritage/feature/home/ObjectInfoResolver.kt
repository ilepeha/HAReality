package com.heritage.feature.home

data class ObjectInfo(
    val title: String,
    val category: String?,
    val shortDescription: String
)

object ObjectInfoResolver {
    fun resolveObjectInfo(rawLabel: String): ObjectInfo {
        val label = rawLabel.trim().lowercase()
        return when {
            label.contains("book") -> ObjectInfo(
                title = "Book",
                category = "Text and media",
                shortDescription = "Books can contain titles, authors, and historical references. Try scanning the cover or a page with text."
            )
            label.contains("painting") || label.contains("artwork") || label.contains("art") ||
                label.contains("mural") || label.contains("fresco") || label.contains("portrait") -> ObjectInfo(
                title = "Painting",
                category = "Artwork",
                shortDescription = "Paintings can contain cultural, historical, and artistic context. Try framing the full artwork for a better result."
            )
            label.contains("photo") || label.contains("photograph") -> ObjectInfo(
                title = "Photograph",
                category = "Archive",
                shortDescription = "Historical photos work best when the whole image is visible. Try avoiding reflections and keep the frame steady."
            )
            label.contains("building") || label.contains("architecture") ||
                label.contains("church") || label.contains("cathedral") || label.contains("tower") -> ObjectInfo(
                title = "Building",
                category = "Architecture",
                shortDescription = "Buildings can reveal architectural style, age, and historical context. Try scanning the facade or nearby sign."
            )
            label.contains("monument") -> ObjectInfo(
                title = "Monument",
                category = "Heritage",
                shortDescription = "Monuments often connect to major events and cultural memory. Try framing the full monument and any plaque."
            )
            label.contains("statue") || label.contains("sculpture") -> ObjectInfo(
                title = "Statue",
                category = "Heritage",
                shortDescription = "Statues often represent historical figures, myths, or cultural symbols. Try scanning the full statue and its plaque."
            )
            label.contains("plaque") -> ObjectInfo(
                title = "Plaque",
                category = "Heritage marker",
                shortDescription = "Plaques often contain names, dates, and context. Switch to QR or text scanning when a readable marker is present."
            )
            label.contains("sign") -> ObjectInfo(
                title = "Sign",
                category = "Wayfinding",
                shortDescription = "Signs can provide names, dates, and directions. Try centering the sign text for a clearer result."
            )
            label.contains("coin") -> ObjectInfo(
                title = "Coin",
                category = "Artefact",
                shortDescription = "Coins can carry rulers, dates, mint marks, and symbols. Try scanning both sides with even lighting."
            )
            label.contains("vase") || label.contains("ceramic") || label.contains("pottery") -> ObjectInfo(
                title = "Ceramic object",
                category = "Artefact",
                shortDescription = "Ceramics can reveal period, use, and origin through shape and decoration. Try capturing the full outline."
            )
            label.contains("chair") -> ObjectInfo(
                title = "Chair",
                category = "Furniture",
                shortDescription = "Furniture style can hint at period and use. Try capturing the full object shape."
            )
            label.contains("table") -> ObjectInfo(
                title = "Table",
                category = "Furniture",
                shortDescription = "Tables can vary by era and function. Capture the full form and nearby context."
            )
            label.contains("bottle") -> ObjectInfo(
                title = "Bottle",
                category = "Everyday object",
                shortDescription = "Try rotating the object to capture labels or markings for more context."
            )
            label.contains("cup") || label.contains("mug") -> ObjectInfo(
                title = "Cup",
                category = "Everyday object",
                shortDescription = "Small objects are easier to detect with steady framing and even lighting."
            )
            label.contains("phone") || label.contains("mobile") -> ObjectInfo(
                title = "Phone",
                category = "Device",
                shortDescription = "Try keeping glare low and showing the full device silhouette."
            )
            label.contains("laptop") || label.contains("computer") -> ObjectInfo(
                title = "Laptop",
                category = "Device",
                shortDescription = "Frame the full device and keyboard area for better category confidence."
            )
            label.contains("plant") || label.contains("flower") -> ObjectInfo(
                title = "Plant",
                category = "Nature",
                shortDescription = "Leaves and shape help recognition. Try a stable frame with clear contrast."
            )
            label.contains("qr") || label.contains("code") -> ObjectInfo(
                title = "Code marker",
                category = "Marker",
                shortDescription = "Looks like a code marker. Switch to QR mode for reliable code scanning."
            )
            label.contains("person") || label.contains("human") -> ObjectInfo(
                title = "Person detected",
                category = "Privacy",
                shortDescription = "For privacy, History in AReality does not identify people."
            )
            else -> ObjectInfo(
                title = rawLabel.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                category = "Unknown",
                shortDescription = "I found an object, but I’m not confident what it is. Try moving closer or improving lighting."
            )
        }
    }
}
