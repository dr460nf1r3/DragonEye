package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import java.time.Clock
import java.time.ZoneId

/** The tools of the chat, with the contracts and the login of the screens. */
@Module
@InstallIn(SingletonComponent::class)
internal object ChatToolsModule {
    @Provides
    fun moments(clock: Clock): Moments = Moments(clock, ZoneId::systemDefault)

    @Provides
    fun toolbox(
        sources: StackSources,
        services: ActionServices,
        actions: SuggestedActions,
        drafts: SilenceDrafts,
        moments: Moments,
    ): Toolbox = Toolbox(sources = sources, services = services, actions = actions, drafts = drafts, moments = moments)
}
