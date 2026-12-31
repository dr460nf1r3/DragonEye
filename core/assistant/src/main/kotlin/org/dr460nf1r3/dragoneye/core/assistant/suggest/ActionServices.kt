package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

/** What a confirmed suggestion writes with. These are the contracts of the screens. */
public data class ActionServices(
    val silences: Silences,
    val dashboards: Dashboards,
    val queries: QueryLogStore,
    val notifications: Notifications,
) {
    public data class Silences(
        val source: AlertSource,
        val control: SilenceControl,
        /** Counts the alerts, and asks for the unlock at a silence of many of them. */
        val remote: RemoteControl,
        /** The visible lists load again after a write. */
        val changes: SilenceChanges,
        /** The name of the user in Grafana, which is the creator of a silence. */
        val creator: suspend (ProfileId) -> Outcome<String>,
    )

    public data class Dashboards(
        val catalog: DashboardCatalog,
        val annotations: AnnotationSource,
        val editor: AnnotationEditor,
    )

    public data class Notifications(
        val store: NotificationStore,
        /** Registers the phone again, because the relay has the matchers. It must return at once. */
        val onMatchersChanged: () -> Unit,
    )
}
