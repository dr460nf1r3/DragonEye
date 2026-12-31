package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.engine.SuggestionWrites
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites
import org.dr460nf1r3.dragoneye.push.AppScope

/**
 * The engine of the chat and the writes of its forms. They are for a view model, because [OwnProfile] ends with the
 * owner of its screen.
 */
@Module
@InstallIn(ViewModelComponent::class)
internal object ChatModule {
    @Provides
    fun services(
        own: OwnProfile,
        models: ModelClient,
        settings: AssistantSettings,
        chats: ChatStore,
        open: OpenChats,
        threads: CalculationThreads,
    ): ChatServices =
        ChatServices(
            own = own,
            models = models,
            settings = settings,
            chats = chats,
            open = open,
            threads = threads,
        )

    @Provides
    fun prefilledWrites(
        services: ChatServices,
        @AppScope writes: CoroutineScope,
    ): PrefilledWrites = SuggestionFormWrites(SuggestionWrites(services, writes))

    /** The answers of an engine end with the scope that the function gets. A confirmed write ends with the process. */
    @Provides
    fun engines(
        services: ChatServices,
        toolbox: Toolbox,
        actions: SuggestedActions,
        moments: Moments,
        @AppScope writes: CoroutineScope,
    ): (CoroutineScope) -> ChatEngine =
        { answers ->
            ChatEngine(
                services = services,
                toolbox = toolbox,
                actions = actions,
                moments = moments,
                scope = answers,
                writes = writes,
            )
        }
}
