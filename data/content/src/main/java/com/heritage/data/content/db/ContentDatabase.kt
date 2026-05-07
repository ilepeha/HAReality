package com.heritage.data.content.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TargetEntity::class,
        SceneEntity::class,
        BodyBlockEntity::class,
        RecognitionRuleEntity::class,
        MediaAssetEntity::class,
        ExternalReferenceEntity::class,
        AppActionEntity::class,
        ReenactmentConfigEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class ContentDatabase : RoomDatabase() {
    abstract fun dao(): ContentDao
}
