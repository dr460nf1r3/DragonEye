package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.prompt.AssistantPrompt
import org.dr460nf1r3.dragoneye.feature.assistant.ChatDeletion
import org.dr460nf1r3.dragoneye.feature.assistant.PromptTexts
import javax.inject.Singleton

/** What the pages of the assistant need from the engine and from the files of the phone. */
@Module
@InstallIn(SingletonComponent::class)
internal object AssistantModule {
    @Provides
    fun prompt(): PromptTexts = PromptTexts(AssistantPrompt.DEFAULT, AssistantPrompt::fixedPart)

    @Provides
    @Singleton
    fun openChats(): OpenChats = OpenChats()

    @Provides
    fun chatDeletion(chats: ChatStore): ChatDeletion = ChatDeletion(chats::deleteAll)
}
