package org.dr460nf1r3.dragoneye.core.assistant.prompt

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

/** What the user sees while the chat opens. The chip above the field shows it, and the model gets it as data. */
@Serializable
public sealed interface ScreenContext {
    /** The screen has nothing that helps, or the user removed the chip. */
    @Serializable
    public data object Nothing : ScreenContext

    @Serializable
    public data class Alerts(
        /** The alerts that the list shows. */
        val active: Int,
        val filter: AlertFilter = AlertFilter(),
    ) : ScreenContext

    @Serializable
    public data class OneAlert(
        val alert: Alert,
    ) : ScreenContext

    @Serializable
    public data class OneDashboard(
        val uid: String,
        val title: String,
        val window: TimeWindow,
        /** The values of the variables as the chips show them. */
        val values: Map<String, String> = emptyMap(),
    ) : ScreenContext

    @Serializable
    public data class Panel(
        val dashboard: OneDashboard,
        val key: PanelKey,
        val title: String,
    ) : ScreenContext

    @Serializable
    public data class Query(
        val query: ConsoleQuery,
    ) : ScreenContext

    @Serializable
    public data class Logs(
        val expression: String,
        val window: TimeWindow,
    ) : ScreenContext

    @Serializable
    public data class Silences(
        val active: Int,
    ) : ScreenContext

    /** An alert group that the app investigates or investigated by itself. */
    @Serializable
    public data class Investigated(
        /** The worst one is first. The list is never empty. */
        val alerts: List<Alert>,
        /** Null while the investigation runs, or if it has no result. */
        val verdict: Verdict? = null,
    ) : ScreenContext
}
