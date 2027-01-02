package org.dr460nf1r3.dragoneye.assistant

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.investigation.InvestigationServices
import org.dr460nf1r3.dragoneye.core.assistant.investigation.InvestigationStart
import org.dr460nf1r3.dragoneye.core.assistant.investigation.Investigator
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.InvestigationQueue
import org.dr460nf1r3.dragoneye.core.notify.InvestigationRun
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.NewAlertListener
import org.dr460nf1r3.dragoneye.core.notify.ShownInvestigations
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import java.time.Clock

/** The assistant that investigates new alerts in the background, also for a profile that is not the active one. */
@Module
@InstallIn(SingletonComponent::class)
internal object InvestigationModule {
    @Provides
    fun listener(
        settings: AssistantSettings,
        store: InvestigationStore,
        queue: InvestigationQueue,
        clock: Clock,
    ): NewAlertListener = InvestigationStart(settings = settings, store = store, queue = queue, clock = clock)

    @Provides
    fun services(
        profiles: ProfileStore,
        owners: ProfileOwners,
        models: ModelClient,
        settings: AssistantSettings,
        chats: ChatStore,
        threads: CalculationThreads,
    ): InvestigationServices =
        InvestigationServices(
            profiles = profiles,
            owners = owners,
            models = models,
            settings = settings,
            chats = chats,
            threads = threads,
        )

    @Provides
    fun states(
        store: InvestigationStore,
        shown: ShownNotifications,
    ): ShownInvestigations = ShownInvestigations(store, shown)

    @Provides
    fun run(
        @ApplicationContext context: Context,
        services: InvestigationServices,
        toolbox: Toolbox,
        source: AlertSource,
        states: ShownInvestigations,
        moments: Moments,
    ): InvestigationRun =
        Investigator(
            services = services,
            toolbox = toolbox,
            source = source,
            states = states,
            moments = moments,
            language = { context.resources.configuration.locales[0] },
        )
}
