package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.ChatDeletion
import org.dr460nf1r3.dragoneye.feature.assistant.PromptTexts

/**
 * What the pages of the assistant need from the other parts of it. Until these parts exist, the assistant stays off,
 * and the setup says that it cannot reach the server.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object AssistantModule {
    @Provides
    fun settings(): AssistantSettings = NoAssistantSettings

    @Provides
    fun client(): ModelClient = NoModelClient

    @Provides
    fun prompt(): PromptTexts = PromptTexts(default = "") { _, _ -> "" }

    @Provides
    fun chats(): ChatDeletion = ChatDeletion { Outcome.Failure(StackError.StorageFailed) }
}
