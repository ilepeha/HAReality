package com.heritage.data.content.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scenes",
    indices = [
        Index(value = ["targetId"]),
        Index(value = ["reenactmentConfigId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ReenactmentConfigEntity::class,
            parentColumns = ["id"],
            childColumns = ["reenactmentConfigId"],
            onDelete = ForeignKey.SET_NULL,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class SceneEntity(
    @PrimaryKey val id: String,
    val targetId: String,
    val sceneType: String,
    val title: String,
    val summary: String,
    val audioGuideAssetId: String?,
    val videoAssetIds: String,
    val actionIds: String,
    val reenactmentConfigId: String?,
    val estimatedDurationSeconds: Int
)

@Entity(
    tableName = "body_blocks",
    indices = [
        Index(value = ["sceneId"]),
        Index(value = ["sceneId", "sortOrder"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = SceneEntity::class,
            parentColumns = ["id"],
            childColumns = ["sceneId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class BodyBlockEntity(
    @PrimaryKey val id: String,
    val sceneId: String,
    val sortOrder: Int,
    val type: String,
    val text: String,
    val spokenVariant: String?,
    val audienceVariant: String?,
    val quizQuestion: String? = null,
    val quizOptions: String? = null, // Packed with |
    val quizCorrectIndex: Int? = null,
    val quizFeedbackCorrect: String? = null,
    val quizFeedbackIncorrect: String? = null
)

@Entity(
    tableName = "recognition_rules",
    indices = [
        Index(value = ["targetId"]),
        Index(value = ["type"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class RecognitionRuleEntity(
    @PrimaryKey val id: String,
    val targetId: String,
    val type: String,
    val fallbackRuleIds: String,
    val imageDatabaseKey: String?,
    val referenceImageName: String?,
    val physicalWidthMeters: Float?,
    val minimumQualityScore: Float?,
    val fixedImage: Boolean?,
    val latitude: Double?,
    val longitude: Double?,
    val radiusMeters: Float?,
    val headingCentreDegrees: Float?,
    val headingToleranceDegrees: Float?,
    val requiresVps: Boolean?,
    val preferredPlacementMode: String?,
    val allowDepthPoints: Boolean?,
    val allowEstimatedPlanes: Boolean?,
    val placementInstruction: String?,
    val qrCodeValue: String? = null
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val type: String,
    val uri: String,
    val cacheKey: String,
    val checksum: String?,
    val mimeType: String,
    val durationMs: Long?,
    val languageTag: String,
    val downloadPolicy: String
)

@Entity(tableName = "external_references")
data class ExternalReferenceEntity(
    @PrimaryKey val id: String,
    val label: String,
    val url: String,
    val sourceName: String,
    val kind: String
)

@Entity(tableName = "app_actions")
data class AppActionEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val label: String,
    val payload: String
)

@Entity(tableName = "reenactment_configs")
data class ReenactmentConfigEntity(
    @PrimaryKey val id: String,
    val type: String,
    val placementStrategy: String,
    val modelAssetIds: String,
    val animationClipIds: String,
    val timelineSteps: String,
    val loopPolicy: String,
    val occlusionMode: String,
    val safetyRadiusMeters: Float? = null,
    val spatialAudioAssetId: String? = null
)
