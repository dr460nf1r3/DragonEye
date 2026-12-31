package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener

/** What a confirmed suggestion of the assistant writes with. */
@Module
@InstallIn(SingletonComponent::class)
internal object ChatActionsModule {
    @Provides
    fun silences(
        source: AlertSource,
        control: SilenceControl,
        remote: RemoteControl,
        changes: SilenceChanges,
        sessions: Sessions,
    ): ActionServices.Silences =
        ActionServices.Silences(
            source = source,
            control = control,
            remote = remote,
            changes = changes,
            creator = sessions::userName,
        )

    @Provides
    fun dashboards(
        catalog: DashboardCatalog,
        annotations: AnnotationSource,
        editor: AnnotationEditor,
    ): ActionServices.Dashboards =
        ActionServices.Dashboards(catalog = catalog, annotations = annotations, editor = editor)

    @Provides
    fun notifications(
        store: NotificationStore,
        listener: PushSettingsListener,
    ): ActionServices.Notifications =
        ActionServices.Notifications(store = store, onMatchersChanged = listener::onChanged)

    @Provides
    fun services(
        silences: ActionServices.Silences,
        dashboards: ActionServices.Dashboards,
        queries: QueryLogStore,
        notifications: ActionServices.Notifications,
    ): ActionServices =
        ActionServices(
            silences = silences,
            dashboards = dashboards,
            queries = queries,
            notifications = notifications,
        )

    @Provides
    fun actions(
        services: ActionServices,
        moments: Moments,
    ): SuggestedActions = SuggestedActions(services, moments)
}
