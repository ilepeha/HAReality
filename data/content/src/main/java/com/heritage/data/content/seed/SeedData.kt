package com.heritage.data.content.seed

import com.heritage.data.content.db.AppActionEntity
import com.heritage.data.content.db.BodyBlockEntity
import com.heritage.data.content.db.ExternalReferenceEntity
import com.heritage.data.content.db.MediaAssetEntity
import com.heritage.data.content.db.RecognitionRuleEntity
import com.heritage.data.content.db.ReenactmentConfigEntity
import com.heritage.data.content.db.SceneEntity
import com.heritage.data.content.db.TargetEntity

object SeedData {
    const val CIVIC_GUIDE_MODEL_ASSET_ID = "model_the_kiss_relief_obj"
    const val DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID = "model_civic_guide_glb"

    private fun List<String>.packed(): String = joinToString("|")

    val targets = listOf(
        TargetEntity(
            id = "painting_mona_lisa",
            kind = "Painting",
            displayName = "Mona Lisa",
            subtitle = "Louvre Museum, Paris",
            shortDescription = "A curated painting story opened through an ARCore Augmented Image database.",
            primaryLocale = "en-GB",
            tags = listOf("painting", "portrait", "renaissance", "louvre").packed(),
            recognitionRuleIds = listOf("rule_mona_augmented_image", "rule_mona_manual").packed(),
            defaultSceneId = "scene_mona_portrait_journey",
            mapLatitude = 48.8606,
            mapLongitude = 2.3376,
            mapLabel = "Louvre Museum",
            externalReferenceIds = listOf("ref_louvre_mona").packed()
        ),
        TargetEntity(
            id = "monument_arc_de_triomphe",
            kind = "Monument",
            displayName = "Arc de Triomphe",
            subtitle = "Place Charles de Gaulle, Paris",
            shortDescription = "A monument scene placed with local plane/depth hit-testing after the visitor chooses the target.",
            primaryLocale = "en-GB",
            tags = listOf("monument", "commemoration", "paris", "public-space").packed(),
            recognitionRuleIds = listOf("rule_arc_plane_placement", "rule_arc_manual").packed(),
            defaultSceneId = "scene_arc_commemoration",
            mapLatitude = 48.8738,
            mapLongitude = 2.2950,
            mapLabel = "Arc de Triomphe",
            externalReferenceIds = listOf("ref_paris_arc").packed()
        ),
        TargetEntity(
            id = "building_alexander_nevsky_cathedral",
            kind = "Building",
            displayName = "St Alexander Nevsky Cathedral",
            subtitle = "Sofia, Bulgaria",
            shortDescription = "An authored outdoor geospatial site with VPS, heading filtering, and local placement fallback.",
            primaryLocale = "en-GB",
            tags = listOf("building", "cathedral", "sofia", "geospatial", "living-history").packed(),
            recognitionRuleIds = listOf("rule_nevsky_geospatial", "rule_nevsky_plane_fallback", "rule_nevsky_manual").packed(),
            defaultSceneId = "scene_nevsky_living_history",
            mapLatitude = 42.6958,
            mapLongitude = 23.3329,
            mapLabel = "St Alexander Nevsky Cathedral",
            externalReferenceIds = listOf("ref_nevsky_official").packed()
        ),
        TargetEntity(
            id = "exhibit_ancient_coin",
            kind = "OldPhoto", // Using OldPhoto as a proxy for museum exhibit for now
            displayName = "Ancient Silver Drachma",
            subtitle = "Regional History Museum",
            shortDescription = "A well-preserved silver drachma from the Hellenistic period, found locally.",
            primaryLocale = "en-GB",
            tags = listOf("exhibit", "coin", "silver", "numismatics").packed(),
            recognitionRuleIds = listOf("rule_coin_qr", "rule_coin_manual").packed(),
            defaultSceneId = "scene_coin_educational",
            mapLatitude = 42.6983,
            mapLongitude = 23.3233,
            mapLabel = "Regional History Museum",
            externalReferenceIds = emptyList<String>().packed()
        )
    )

    val recognitionRules = listOf(
        RecognitionRuleEntity(
            id = "rule_mona_augmented_image",
            targetId = "painting_mona_lisa",
            type = "AugmentedImage",
            fallbackRuleIds = listOf("rule_mona_manual").packed(),
            imageDatabaseKey = "louvre_paintings_m1",
            referenceImageName = "mona_lisa_reference",
            physicalWidthMeters = 0.53f,
            minimumQualityScore = 75f,
            fixedImage = true,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = null
        ),
        RecognitionRuleEntity(
            id = "rule_mona_manual",
            targetId = "painting_mona_lisa",
            type = "ManualSelection",
            fallbackRuleIds = "",
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = null
        ),
        RecognitionRuleEntity(
            id = "rule_arc_plane_placement",
            targetId = "monument_arc_de_triomphe",
            type = "PlanePlacement",
            fallbackRuleIds = listOf("rule_arc_manual").packed(),
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = "DepthHitTest",
            allowDepthPoints = true,
            allowEstimatedPlanes = true,
            placementInstruction = "Tap a detected surface near the monument to pin the story marker."
        ),
        RecognitionRuleEntity(
            id = "rule_arc_manual",
            targetId = "monument_arc_de_triomphe",
            type = "ManualSelection",
            fallbackRuleIds = "",
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = null
        ),
        RecognitionRuleEntity(
            id = "rule_nevsky_geospatial",
            targetId = "building_alexander_nevsky_cathedral",
            type = "GeospatialSite",
            fallbackRuleIds = listOf("rule_nevsky_plane_fallback", "rule_nevsky_manual").packed(),
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = 42.6958,
            longitude = 23.3329,
            radiusMeters = 120f,
            headingCentreDegrees = 270f,
            headingToleranceDegrees = 85f,
            requiresVps = true,
            preferredPlacementMode = "TerrainAnchor",
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = "Use VPS and heading to resolve the cathedral, then place a terrain anchor near the authored facade viewpoint."
        ),
        RecognitionRuleEntity(
            id = "rule_nevsky_plane_fallback",
            targetId = "building_alexander_nevsky_cathedral",
            type = "PlanePlacement",
            fallbackRuleIds = listOf("rule_nevsky_manual").packed(),
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = "DepthHitTest",
            allowDepthPoints = true,
            allowEstimatedPlanes = true,
            placementInstruction = "If VPS or accuracy is weak, tap a nearby stable surface to place the living-history marker."
        ),
        RecognitionRuleEntity(
            id = "rule_nevsky_manual",
            targetId = "building_alexander_nevsky_cathedral",
            type = "ManualSelection",
            fallbackRuleIds = "",
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = null
        ),
        RecognitionRuleEntity(
            id = "rule_coin_qr",
            targetId = "exhibit_ancient_coin",
            type = "QrCode",
            fallbackRuleIds = listOf("rule_coin_manual").packed(),
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = "Scan the QR code next to the exhibit to see the coin's history.",
            qrCodeValue = "EXHIBIT_COIN_001"
        ),
        RecognitionRuleEntity(
            id = "rule_coin_manual",
            targetId = "exhibit_ancient_coin",
            type = "ManualSelection",
            fallbackRuleIds = "",
            imageDatabaseKey = null,
            referenceImageName = null,
            physicalWidthMeters = null,
            minimumQualityScore = null,
            fixedImage = null,
            latitude = null,
            longitude = null,
            radiusMeters = null,
            headingCentreDegrees = null,
            headingToleranceDegrees = null,
            requiresVps = null,
            preferredPlacementMode = null,
            allowDepthPoints = null,
            allowEstimatedPlanes = null,
            placementInstruction = null
        )
    )

    val scenes = listOf(
        SceneEntity(
            id = "scene_mona_portrait_journey",
            targetId = "painting_mona_lisa",
            sceneType = "painting_story_overlay",
            title = "The Portrait and Its Journey",
            summary = "A concise story layer about patronage, travel, conservation, and fame.",
            audioGuideAssetId = "audio_mona_lisa_en_gb",
            videoAssetIds = "",
            actionIds = listOf("action_learn_more", "action_listen", "action_show_map").packed(),
            reenactmentConfigId = null,
            estimatedDurationSeconds = 120
        ),
        SceneEntity(
            id = "scene_arc_commemoration",
            targetId = "monument_arc_de_triomphe",
            sceneType = "monument_speech_scene",
            title = "Commemoration in Stone",
            summary = "A marker-based introduction to the monument's civic setting and symbolic programme.",
            audioGuideAssetId = "audio_arc_de_triomphe_en_gb",
            videoAssetIds = "",
            actionIds = listOf("action_learn_more", "action_listen", "action_show_map").packed(),
            reenactmentConfigId = "reenactment_arc_future_character",
            estimatedDurationSeconds = 150
        ),
        SceneEntity(
            id = "scene_nevsky_living_history",
            targetId = "building_alexander_nevsky_cathedral",
            sceneType = "historical_character_narration",
            title = "A Voice at the Square",
            summary = "A living-history character scene anchored near the cathedral after deterministic geospatial resolution.",
            audioGuideAssetId = "audio_nevsky_intro_en_gb",
            videoAssetIds = "",
            actionIds = listOf("action_learn_more", "action_listen", "action_show_map", "action_ask_assistant").packed(),
            reenactmentConfigId = "reenactment_nevsky_civic_guide",
            estimatedDurationSeconds = 180
        ),
        SceneEntity(
            id = "scene_coin_educational",
            targetId = "exhibit_ancient_coin",
            sceneType = "photo_restoration_scene",
            title = "The Life of a Coin",
            summary = "Explore the craftsmanship and economic reach of ancient silver coinage.",
            audioGuideAssetId = null,
            videoAssetIds = "",
            actionIds = listOf("action_learn_more", "action_take_quiz").packed(),
            reenactmentConfigId = null,
            estimatedDurationSeconds = 60
        )
    )

    val bodyBlocks = listOf(
        BodyBlockEntity(
            id = "body_mona_1",
            sceneId = "scene_mona_portrait_journey",
            sortOrder = 0,
            type = "Paragraph",
            text = "This scene is authored for a known painting target. The app does not guess what the visitor is seeing; ARCore matches the curated reference image from the selected venue database.",
            spokenVariant = "This story opens only when the curated reference image is recognised.",
            audienceVariant = "general"
        ),
        BodyBlockEntity(
            id = "body_mona_2",
            sceneId = "scene_mona_portrait_journey",
            sortOrder = 1,
            type = "FactCard",
            text = "Known physical width: 0.53 m. Including width metadata helps ARCore stabilise scale for fixed paintings.",
            spokenVariant = null,
            audienceVariant = "curious"
        ),
        BodyBlockEntity(
            id = "body_arc_1",
            sceneId = "scene_arc_commemoration",
            sortOrder = 0,
            type = "Paragraph",
            text = "For milestone 1, monuments are not visually recognised. The visitor chooses a nearby authored target and places a spatial marker with a plane or depth hit-test.",
            spokenVariant = "This monument scene is resolved deterministically, then pinned with a local hit-test.",
            audienceVariant = "general"
        ),
        BodyBlockEntity(
            id = "body_arc_2",
            sceneId = "scene_arc_commemoration",
            sortOrder = 1,
            type = "Caption",
            text = "Geospatial and heading filters are scaffolded for milestone 2, but not required for this local placement slice.",
            spokenVariant = null,
            audienceVariant = "technical"
        ),
        BodyBlockEntity(
            id = "body_nevsky_1",
            sceneId = "scene_nevsky_living_history",
            sortOrder = 0,
            type = "Paragraph",
            text = "This outdoor scene is resolved from authored location, heading and VPS signals. It does not identify buildings with generic computer vision.",
            spokenVariant = "The cathedral story opens from authored geospatial rules, not generic visual recognition.",
            audienceVariant = "general"
        ),
        BodyBlockEntity(
            id = "body_nevsky_2",
            sceneId = "scene_nevsky_living_history",
            sortOrder = 1,
            type = "Timeline",
            text = "The character timeline introduces the square, the dedication, and the public memory attached to the site.",
            spokenVariant = null,
            audienceVariant = "general"
        ),
        BodyBlockEntity(
            id = "body_coin_1",
            sceneId = "scene_coin_educational",
            sortOrder = 0,
            type = "Paragraph",
            text = "This drachma features the head of Alexander the Great wearing the horns of Ammon. It represents the Hellenic influence in the region.",
            spokenVariant = null,
            audienceVariant = "general"
        ),
        BodyBlockEntity(
            id = "body_coin_quiz",
            sceneId = "scene_coin_educational",
            sortOrder = 1,
            type = "Quiz",
            text = "Who is depicted on this coin?",
            spokenVariant = null,
            audienceVariant = "general",
            quizQuestion = "Which historical figure is represented on this drachma?",
            quizOptions = "Julius Caesar|Alexander the Great|Pericles|Perseus",
            quizCorrectIndex = 1,
            quizFeedbackCorrect = "Correct! Alexander the Great is often depicted with horns of Ammon on these coins.",
            quizFeedbackIncorrect = "Not quite. Look closer at the horns and the profile; it's Alexander the Great."
        )
    )

    val mediaAssets = listOf(
        MediaAssetEntity(
            id = "audio_mona_lisa_en_gb",
            type = "Audio",
            uri = "asset:///audio/sample-guide.wav",
            cacheKey = "audio/sample-guide.wav",
            checksum = null,
            mimeType = "audio/wav",
            durationMs = 2_000,
            languageTag = "en-GB",
            downloadPolicy = "Bundled"
        ),
        MediaAssetEntity(
            id = "audio_arc_de_triomphe_en_gb",
            type = "Audio",
            uri = "asset:///audio/sample-guide.wav",
            cacheKey = "audio/sample-guide.wav",
            checksum = null,
            mimeType = "audio/wav",
            durationMs = 2_000,
            languageTag = "en-GB",
            downloadPolicy = "Bundled"
        ),
        MediaAssetEntity(
            id = "audio_nevsky_intro_en_gb",
            type = "Audio",
            uri = "asset:///audio/sample-guide.wav",
            cacheKey = "audio/sample-guide.wav",
            checksum = null,
            mimeType = "audio/wav",
            durationMs = 2_000,
            languageTag = "en-GB",
            downloadPolicy = "Bundled"
        ),
        MediaAssetEntity(
            id = CIVIC_GUIDE_MODEL_ASSET_ID,
            type = "Model3d",
            uri = "asset:///ar/models/the_kiss_relief.obj",
            cacheKey = "ar/models/the_kiss_relief.obj",
            checksum = null,
            mimeType = "model/vnd.wavefront.obj",
            durationMs = null,
            languageTag = "und",
            downloadPolicy = "Bundled"
        ),
        MediaAssetEntity(
            id = "transcript_nevsky_en_gb",
            type = "Transcript",
            uri = "asset:///transcripts/nevsky-en-gb.txt",
            cacheKey = "transcripts/nevsky-en-gb.txt",
            checksum = null,
            mimeType = "text/plain",
            durationMs = null,
            languageTag = "en-GB",
            downloadPolicy = "Bundled"
        )
    )

    val externalReferences = listOf(
        ExternalReferenceEntity(
            id = "ref_louvre_mona",
            label = "Louvre collection entry",
            url = "https://collections.louvre.fr/en/ark:/53355/cl010062370",
            sourceName = "Louvre",
            kind = "MuseumCatalogue"
        ),
        ExternalReferenceEntity(
            id = "ref_paris_arc",
            label = "Official monument information",
            url = "https://www.paris-arc-de-triomphe.fr/en/",
            sourceName = "Centre des monuments nationaux",
            kind = "OfficialSite"
        ),
        ExternalReferenceEntity(
            id = "ref_nevsky_official",
            label = "Official cathedral information",
            url = "https://www.cathedral.bg/",
            sourceName = "St Alexander Nevsky Cathedral",
            kind = "OfficialSite"
        )
    )

    val actions = listOf(
        AppActionEntity(
            id = "action_learn_more",
            kind = "LearnMore",
            label = "Learn More",
            payload = "open_detail"
        ),
        AppActionEntity(
            id = "action_listen",
            kind = "Listen",
            label = "Listen",
            payload = "play_scene_audio"
        ),
        AppActionEntity(
            id = "action_show_map",
            kind = "ShowMap",
            label = "Show Map",
            payload = "open_geo_intent"
        ),
        AppActionEntity(
            id = "action_ask_assistant",
            kind = "AskAssistant",
            label = "Ask",
            payload = "target_scoped_qa"
        ),
        AppActionEntity(
            id = "action_take_quiz",
            kind = "TakeQuiz",
            label = "Take Quiz",
            payload = "open_quiz"
        )
    )

    val reenactmentConfigs = listOf(
        ReenactmentConfigEntity(
            id = "reenactment_arc_future_character",
            type = "CharacterNarration",
            placementStrategy = "PlaneHitTest",
            modelAssetIds = "",
            animationClipIds = "",
            timelineSteps = listOf("intro_marker", "future_character_slot").packed(),
            loopPolicy = "PlayOnce",
            occlusionMode = "DepthWhenAvailable",
            safetyRadiusMeters = 1.5f,
            spatialAudioAssetId = null
        ),
        ReenactmentConfigEntity(
            id = "reenactment_nevsky_civic_guide",
            type = "CharacterNarration",
            placementStrategy = "TerrainAnchor",
            modelAssetIds = listOf(CIVIC_GUIDE_MODEL_ASSET_ID).packed(),
            animationClipIds = listOf("idle", "gesture_left", "point_to_facade").packed(),
            timelineSteps = listOf(
                "0:intro:audio_nevsky_intro_en_gb:The guide arrives in the square.",
                "45000:gesture_left::The story turns towards the cathedral facade.",
                "110000:point_to_facade::The guide closes with a prompt to explore details."
            ).packed(),
            loopPolicy = "PlayOnce",
            occlusionMode = "DepthWhenAvailable",
            safetyRadiusMeters = 2.0f,
            spatialAudioAssetId = "audio_nevsky_intro_en_gb"
        )
    )
}
