package com.heritage.domain.story.ai

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {
    @Binds
    @Singleton
    abstract fun bindProvider(provider: RemoteAiEnrichmentProvider): AiEnrichmentProvider

    @Binds
    @Singleton
    abstract fun bindCache(cache: InMemoryAiEnrichmentCache): AiEnrichmentCache

    @Binds
    @Singleton
    abstract fun bindSafety(policy: TargetScopedAiSafetyPolicy): AiSafetyPolicy

    @Binds
    @Singleton
    abstract fun bindTelemetry(sink: ObservabilityAiTelemetrySink): AiTelemetrySink
}
