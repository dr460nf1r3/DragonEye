package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import java.time.Duration

internal val FIRING =
    AlertItems.Row(
        name = "TargetDown",
        state = State.FIRING,
        since = NOW - Duration.ofMinutes(42),
        labels = mapOf("severity" to "critical", "job" to "node"),
        alerts = AlertItems.Alerts(shown = 3, hidden = 0),
    )
internal val PENDING =
    AlertItems.Row(
        name = "DiskAlmostFull",
        state = State.PENDING,
        since = NOW - Duration.ofMinutes(5),
        labels = mapOf("severity" to "warning", "job" to "node", "mountpoint" to "/var/lib/prometheus"),
        alerts = AlertItems.Alerts(shown = 1, hidden = 2),
    )
internal val QUIET =
    AlertItems.Row(
        name = "CertificateExpires",
        state = State.INACTIVE,
        since = null,
        labels = mapOf("severity" to "info"),
        alerts = AlertItems.Alerts(shown = 0, hidden = 0),
    )

/** Alerts in one list, or the reason why there are none. */
internal fun alerts(
    vararg rows: AlertItems.Row,
    unread: AlertItems.Unread? = null,
) = AlertItems(
    sections = if (rows.isEmpty()) emptyList() else listOf(AlertItems.Section(labels = null, rows = rows.toList())),
    count = rows.size,
    unread = unread,
)

/** Starred dashboards that open with the time of this one. */
internal fun starred(vararg titles: String) =
    DashboardItems(
        sections = listOf(DashboardItems.Section(DashboardItems.Kind.STARRED, titles.map(::entry))),
        start = DashboardStart(LAST_3_HOURS),
    )

internal fun entry(
    title: String,
    folder: String? = null,
) = DashboardItems.Entry(uid = title, title = title, folder = folder)

/** The time that opens with each annotation of the samples. */
internal val NOTE_WINDOW = TimeWindow(from = "1772000000000", to = "1772001200000")

/** One annotation at the present that opens the dashboard with this [uid], and its [panel] too. */
internal fun annotationOf(
    text: String,
    uid: String,
    panel: PanelKey? = null,
) = AnnotationItems(listOf(AnnotationItems.Row(annotation = note(text), target = targetOf(uid), panel = panel)))

internal fun note(
    text: String,
    tags: List<String> = emptyList(),
    author: String? = null,
) = ChartEvent.Annotation(
    start = NOW,
    end = null,
    text = text,
    tags = tags,
    color = "red",
    author = author,
)

internal fun targetOf(uid: String) = ResolvedLink.Target.OneDashboard(uid, DashboardStart(NOTE_WINDOW))

internal fun answer(items: PanelItems?) =
    PanelState.Ready(PanelData(frames = emptyList(), errors = emptyMap(), items = items), RANGE, NOW)
