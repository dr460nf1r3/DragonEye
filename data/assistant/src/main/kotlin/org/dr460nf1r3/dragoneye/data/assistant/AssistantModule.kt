package org.dr460nf1r3.dragoneye.data.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import javax.inject.Singleton
import kotlin.time.toKotlinDuration

@Module
@InstallIn(SingletonComponent::class)
internal object AssistantModule {
    @Provides
    @Singleton
    fun models(trust: ModelTrust): ModelClient =
        HttpModelClient(trust, AssistantLimits.TIME_WITHOUT_SIGN.toKotlinDuration())
}
