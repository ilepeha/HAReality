package com.heritage.data.content.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargets(targets: List<TargetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyBlocks(blocks: List<BodyBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecognitionRules(rules: List<RecognitionRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaAssets(assets: List<MediaAssetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExternalReferences(references: List<ExternalReferenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActions(actions: List<AppActionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReenactmentConfigs(configs: List<ReenactmentConfigEntity>)
}
