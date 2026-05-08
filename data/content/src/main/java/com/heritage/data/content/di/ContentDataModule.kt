package com.heritage.data.content.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.heritage.core.model.DomainContentRepository
import com.heritage.data.content.ContentRepository
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.data.content.UserPreferencesStore
import com.heritage.data.content.auth.RemoteAuthGateway
import com.heritage.data.content.auth.RemoteAuthGatewayImpl
import com.heritage.data.content.db.ContentDao
import com.heritage.data.content.db.ContentDatabase
import com.heritage.data.content.repo.DomainContentRepositoryAdapter
import com.heritage.data.content.repo.RoomContentRepository
import com.heritage.data.content.seed.SeedData
import com.heritage.data.content.scanner.ArCatalogService
import com.heritage.data.content.scanner.LocalArCatalogService
import com.heritage.data.content.scanner.LocalScanHistoryService
import com.heritage.data.content.scanner.ScanHistoryService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ContentDatabaseModule {
    private val Migration1To2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE body_blocks ADD COLUMN quizQuestion TEXT")
            db.execSQL("ALTER TABLE body_blocks ADD COLUMN quizOptions TEXT")
            db.execSQL("ALTER TABLE body_blocks ADD COLUMN quizCorrectIndex INTEGER")
            db.execSQL("ALTER TABLE body_blocks ADD COLUMN quizFeedbackCorrect TEXT")
            db.execSQL("ALTER TABLE body_blocks ADD COLUMN quizFeedbackIncorrect TEXT")
            db.execSQL("ALTER TABLE recognition_rules ADD COLUMN qrCodeValue TEXT")
            db.execSQL("ALTER TABLE reenactment_configs ADD COLUMN safetyRadiusMeters REAL")
            db.execSQL("ALTER TABLE reenactment_configs ADD COLUMN spatialAudioAssetId TEXT")
        }
    }

    private val Migration2To3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) = Unit
    }

    private val Migration3To4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) = Unit
    }

    private val Migration4To5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("PRAGMA foreign_keys=OFF")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS scenes_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    targetId TEXT NOT NULL,
                    sceneType TEXT NOT NULL,
                    title TEXT NOT NULL,
                    summary TEXT NOT NULL,
                    audioGuideAssetId TEXT,
                    videoAssetIds TEXT NOT NULL,
                    actionIds TEXT NOT NULL,
                    reenactmentConfigId TEXT,
                    estimatedDurationSeconds INTEGER NOT NULL,
                    FOREIGN KEY(targetId) REFERENCES targets(id) ON UPDATE CASCADE ON DELETE CASCADE,
                    FOREIGN KEY(reenactmentConfigId) REFERENCES reenactment_configs(id) ON UPDATE CASCADE ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO scenes_new (
                    id, targetId, sceneType, title, summary, audioGuideAssetId, videoAssetIds, actionIds, reenactmentConfigId, estimatedDurationSeconds
                )
                SELECT
                    s.id,
                    s.targetId,
                    s.sceneType,
                    s.title,
                    s.summary,
                    s.audioGuideAssetId,
                    s.videoAssetIds,
                    s.actionIds,
                    CASE
                        WHEN s.reenactmentConfigId IS NOT NULL AND EXISTS(
                            SELECT 1 FROM reenactment_configs r WHERE r.id = s.reenactmentConfigId
                        ) THEN s.reenactmentConfigId
                        ELSE NULL
                    END,
                    s.estimatedDurationSeconds
                FROM scenes s
                INNER JOIN targets t ON t.id = s.targetId
                """.trimIndent()
            )
            db.execSQL("DROP TABLE scenes")
            db.execSQL("ALTER TABLE scenes_new RENAME TO scenes")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_scenes_targetId ON scenes(targetId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_scenes_reenactmentConfigId ON scenes(reenactmentConfigId)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS body_blocks_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    sceneId TEXT NOT NULL,
                    sortOrder INTEGER NOT NULL,
                    type TEXT NOT NULL,
                    text TEXT NOT NULL,
                    spokenVariant TEXT,
                    audienceVariant TEXT,
                    quizQuestion TEXT,
                    quizOptions TEXT,
                    quizCorrectIndex INTEGER,
                    quizFeedbackCorrect TEXT,
                    quizFeedbackIncorrect TEXT,
                    FOREIGN KEY(sceneId) REFERENCES scenes(id) ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO body_blocks_new (
                    id, sceneId, sortOrder, type, text, spokenVariant, audienceVariant, quizQuestion, quizOptions, quizCorrectIndex, quizFeedbackCorrect, quizFeedbackIncorrect
                )
                SELECT
                    b.id, b.sceneId, b.sortOrder, b.type, b.text, b.spokenVariant, b.audienceVariant, b.quizQuestion, b.quizOptions, b.quizCorrectIndex, b.quizFeedbackCorrect, b.quizFeedbackIncorrect
                FROM body_blocks b
                INNER JOIN scenes s ON s.id = b.sceneId
                """.trimIndent()
            )
            db.execSQL("DROP TABLE body_blocks")
            db.execSQL("ALTER TABLE body_blocks_new RENAME TO body_blocks")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_body_blocks_sceneId ON body_blocks(sceneId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_body_blocks_sceneId_sortOrder ON body_blocks(sceneId, sortOrder)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recognition_rules_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    targetId TEXT NOT NULL,
                    type TEXT NOT NULL,
                    fallbackRuleIds TEXT NOT NULL,
                    imageDatabaseKey TEXT,
                    referenceImageName TEXT,
                    physicalWidthMeters REAL,
                    minimumQualityScore REAL,
                    fixedImage INTEGER,
                    latitude REAL,
                    longitude REAL,
                    radiusMeters REAL,
                    headingCentreDegrees REAL,
                    headingToleranceDegrees REAL,
                    requiresVps INTEGER,
                    preferredPlacementMode TEXT,
                    allowDepthPoints INTEGER,
                    allowEstimatedPlanes INTEGER,
                    placementInstruction TEXT,
                    qrCodeValue TEXT,
                    FOREIGN KEY(targetId) REFERENCES targets(id) ON UPDATE CASCADE ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO recognition_rules_new (
                    id, targetId, type, fallbackRuleIds, imageDatabaseKey, referenceImageName, physicalWidthMeters, minimumQualityScore, fixedImage, latitude, longitude, radiusMeters, headingCentreDegrees, headingToleranceDegrees, requiresVps, preferredPlacementMode, allowDepthPoints, allowEstimatedPlanes, placementInstruction, qrCodeValue
                )
                SELECT
                    rr.id, rr.targetId, rr.type, rr.fallbackRuleIds, rr.imageDatabaseKey, rr.referenceImageName, rr.physicalWidthMeters, rr.minimumQualityScore, rr.fixedImage, rr.latitude, rr.longitude, rr.radiusMeters, rr.headingCentreDegrees, rr.headingToleranceDegrees, rr.requiresVps, rr.preferredPlacementMode, rr.allowDepthPoints, rr.allowEstimatedPlanes, rr.placementInstruction, rr.qrCodeValue
                FROM recognition_rules rr
                INNER JOIN targets t ON t.id = rr.targetId
                """.trimIndent()
            )
            db.execSQL("DROP TABLE recognition_rules")
            db.execSQL("ALTER TABLE recognition_rules_new RENAME TO recognition_rules")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recognition_rules_targetId ON recognition_rules(targetId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recognition_rules_type ON recognition_rules(type)")

            db.execSQL("PRAGMA foreign_keys=ON")
        }
    }

    private val Migration5To6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                UPDATE reenactment_configs
                SET modelAssetIds = REPLACE(modelAssetIds, '${SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID}', '${SeedData.CIVIC_GUIDE_MODEL_ASSET_ID}')
                WHERE modelAssetIds LIKE '%${SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID}%'
                """.trimIndent()
            )
            db.execSQL(
                """
                DELETE FROM media_assets
                WHERE id = '${SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID}'
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideContentDatabase(@ApplicationContext context: Context): ContentDatabase =
        Room.databaseBuilder(context, ContentDatabase::class.java, "heritage_content.db")
            .addMigrations(*contentMigrations())
            .build()

    @Provides
    fun provideContentDao(database: ContentDatabase): ContentDao = database.dao()

    internal fun contentMigrations(): Array<Migration> = arrayOf(
        Migration1To2,
        Migration2To3,
        Migration3To4,
        Migration4To5,
        Migration5To6
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ContentRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindContentRepository(repository: RoomContentRepository): ContentRepository

    @Binds
    @Singleton
    abstract fun bindDomainContentRepository(repository: DomainContentRepositoryAdapter): DomainContentRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(store: UserPreferencesStore): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindScanHistoryService(service: LocalScanHistoryService): ScanHistoryService

    @Binds
    @Singleton
    abstract fun bindArCatalogService(service: LocalArCatalogService): ArCatalogService

    @Binds
    @Singleton
    abstract fun bindRemoteAuthGateway(gateway: RemoteAuthGatewayImpl): RemoteAuthGateway
}
