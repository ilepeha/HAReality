package com.heritage.data.content.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "targets")
data class TargetEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val displayName: String,
    val subtitle: String,
    val shortDescription: String,
    val primaryLocale: String,
    val tags: String,
    val recognitionRuleIds: String,
    val defaultSceneId: String,
    val mapLatitude: Double,
    val mapLongitude: Double,
    val mapLabel: String?,
    val externalReferenceIds: String
)
