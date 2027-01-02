package org.dr460nf1r3.dragoneye.core.device

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.device.settings.FileAssistantSettings
import org.dr460nf1r3.dragoneye.core.device.settings.FileChatStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileInvestigationStore
import org.dr460nf1r3.dragoneye.core.model.ProfileData

/** What the assistant keeps of a profile. */
@Module
@InstallIn(SingletonComponent::class)
internal interface AssistantDataModule {
    @Binds
    @IntoSet
    fun assistant(store: FileAssistantSettings): ProfileData

    @Binds
    @IntoSet
    fun chats(store: FileChatStore): ProfileData

    @Binds
    @IntoSet
    fun investigations(store: FileInvestigationStore): ProfileData

    companion object {
        @Provides
        fun assistantSettings(files: DeviceFiles): FileAssistantSettings = files.assistant

        @Provides
        fun chatStore(files: DeviceFiles): FileChatStore = files.chats

        @Provides
        fun investigationStore(files: DeviceFiles): FileInvestigationStore = files.investigations
    }
}
