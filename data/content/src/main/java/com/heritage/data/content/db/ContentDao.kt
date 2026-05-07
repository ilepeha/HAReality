package com.heritage.data.content.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentDao {
    @Query("SELECT * FROM targets ORDER BY displayName")
    fun observeTargets(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM targets WHERE id = :targetId LIMIT 1")
    suspend fun getTarget(targetId: String): TargetEntity?

    @Query("SELECT * FROM scenes WHERE id = :sceneId LIMIT 1")
    suspend fun getScene(sceneId: String): SceneEntity?

    @Query("SELECT * FROM body_blocks WHERE sceneId = :sceneId ORDER BY sortOrder")
    suspend fun getBodyBlocks(sceneId: String): List<BodyBlockEntity>

    @Query("SELECT * FROM recognition_rules WHERE id IN (:ruleIds)")
    suspend fun getRecognitionRules(ruleIds: List<String>): List<RecognitionRuleEntity>

    @Query("SELECT * FROM recognition_rules WHERE targetId = :targetId")
    suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRuleEntity>

    @Query("SELECT * FROM recognition_rules WHERE type = :type")
    suspend fun getRecognitionRulesByType(type: String): List<RecognitionRuleEntity>

    @Query("SELECT * FROM media_assets WHERE id = :assetId LIMIT 1")
    suspend fun getMediaAsset(assetId: String): MediaAssetEntity?

    @Query("SELECT * FROM media_assets WHERE downloadPolicy IN (:policies)")
    suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAssetEntity>

    @Query("SELECT * FROM app_actions WHERE id IN (:actionIds)")
    suspend fun getActions(actionIds: List<String>): List<AppActionEntity>

    @Query("SELECT * FROM external_references WHERE id = :referenceId LIMIT 1")
    suspend fun getExternalReference(referenceId: String): ExternalReferenceEntity?

    @Query("SELECT * FROM reenactment_configs WHERE id = :configId LIMIT 1")
    suspend fun getReenactmentConfig(configId: String): ReenactmentConfigEntity?

    @Query("SELECT COUNT(*) FROM targets")
    suspend fun targetCount(): Int

    @Query("SELECT COUNT(*) FROM targets WHERE id IN (:ids)")
    suspend fun targetCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM recognition_rules WHERE id IN (:ids)")
    suspend fun recognitionRuleCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM scenes WHERE id IN (:ids)")
    suspend fun sceneCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM body_blocks WHERE id IN (:ids)")
    suspend fun bodyBlockCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM media_assets WHERE id IN (:ids)")
    suspend fun mediaAssetCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM external_references WHERE id IN (:ids)")
    suspend fun externalReferenceCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM app_actions WHERE id IN (:ids)")
    suspend fun actionCountByIds(ids: List<String>): Int

    @Query("SELECT COUNT(*) FROM reenactment_configs WHERE id IN (:ids)")
    suspend fun reenactmentConfigCountByIds(ids: List<String>): Int

    @Query("DELETE FROM media_assets WHERE id IN (:assetIds)")
    suspend fun deleteMediaAssetsByIds(assetIds: List<String>)

    @Query(
        """
        UPDATE reenactment_configs
        SET modelAssetIds = REPLACE(modelAssetIds, :deprecatedModelAssetId, :replacementModelAssetId)
        WHERE modelAssetIds LIKE '%' || :deprecatedModelAssetId || '%'
        """
    )
    suspend fun replaceReenactmentModelAssetId(
        deprecatedModelAssetId: String,
        replacementModelAssetId: String
    )

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTargets(targets: List<TargetEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBodyBlocks(blocks: List<BodyBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecognitionRules(rules: List<RecognitionRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMediaAssets(assets: List<MediaAssetEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExternalReferences(references: List<ExternalReferenceEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActions(actions: List<AppActionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReenactmentConfigs(configs: List<ReenactmentConfigEntity>)

    @Transaction
    suspend fun cleanupDeprecatedSeedData(
        deprecatedMediaAssetIds: List<String>,
        deprecatedModelAssetId: String,
        replacementModelAssetId: String
    ) {
        if (deprecatedModelAssetId.isNotBlank() && replacementModelAssetId.isNotBlank()) {
            replaceReenactmentModelAssetId(deprecatedModelAssetId, replacementModelAssetId)
        }
        if (deprecatedMediaAssetIds.isNotEmpty()) {
            deleteMediaAssetsByIds(deprecatedMediaAssetIds)
        }
    }

    @Transaction
    suspend fun insertSeedData(
        targets: List<TargetEntity>,
        recognitionRules: List<RecognitionRuleEntity>,
        scenes: List<SceneEntity>,
        bodyBlocks: List<BodyBlockEntity>,
        mediaAssets: List<MediaAssetEntity>,
        externalReferences: List<ExternalReferenceEntity>,
        actions: List<AppActionEntity>,
        reenactmentConfigs: List<ReenactmentConfigEntity>,
        deprecatedMediaAssetIds: List<String>,
        deprecatedModelAssetId: String,
        replacementModelAssetId: String
    ) {
        cleanupDeprecatedSeedData(
            deprecatedMediaAssetIds = deprecatedMediaAssetIds,
            deprecatedModelAssetId = deprecatedModelAssetId,
            replacementModelAssetId = replacementModelAssetId
        )
        insertTargets(targets)
        insertRecognitionRules(recognitionRules)
        insertScenes(scenes)
        insertBodyBlocks(bodyBlocks)
        insertMediaAssets(mediaAssets)
        insertExternalReferences(externalReferences)
        insertActions(actions)
        insertReenactmentConfigs(reenactmentConfigs)
    }
}
