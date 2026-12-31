package org.dr460nf1r3.dragoneye.core.assistant

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Duration
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-31T12:00:00Z")
internal val HOUR: Duration = Duration.ofHours(1)

/** It has each service. */
internal val PROFILE =
    SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org", lokiUid = "loki")

/** The name of the alert and the [instance] are the fingerprint. */
internal fun alert(
    name: String,
    instance: String = "a",
    severity: String = "critical",
    state: AlertState = AlertState.ACTIVE,
): Alert =
    Alert(
        fingerprint = Fingerprint("$name-$instance"),
        labels = mapOf("alertname" to name, "instance" to instance, "severity" to severity),
        annotations = mapOf("summary" to "$name on $instance"),
        state = state,
        receivers = listOf("default"),
        startedAt = NOW - HOUR,
        silencedBy = emptyList(),
        generatorUrl = null,
    )

internal fun silence(
    id: String = "s1",
    state: SilenceState = SilenceState.ACTIVE,
): Silence =
    Silence(
        id = SilenceId(id),
        matchers = listOf(LabelMatcher(name = "alertname", value = "DiskFull")),
        start = NOW - HOUR,
        end = NOW + HOUR,
        creator = "another",
        comment = "New disk",
        annotations = emptyMap(),
        state = state,
    )

/** One series with a value each minute. The last one is now. */
internal fun series(
    values: List<Double?>,
    labels: Map<String, String> = mapOf("job" to "node"),
): Frame {
    val times = values.indices.map { NOW.minusSeconds(60L * (values.lastIndex - it)).toEpochMilli() }
    return Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                Field(name = "Time", labels = emptyMap(), displayName = null, column = Column.Times(times)),
                Field(name = "Value", labels = labels, displayName = null, column = Column.Numbers(values)),
            ),
    )
}

internal fun dataOf(vararg frames: Frame) = PanelData(frames.toList(), errors = emptyMap())

internal fun panel(
    key: String,
    title: String = "CPU",
    expression: String = "up",
): Panel =
    Console(FakeDashboardViewer())
        .panel(PROFILE, ConsoleQuery(expression, ConsoleQuery.Mode.GRAPH))
        .copy(key = PanelKey(key), title = title, id = 7)

internal fun dashboard(vararg panels: Panel): Dashboard =
    Dashboard(
        uid = "nodes",
        title = "Nodes",
        window = TimeWindow(from = "now-1h", to = "now"),
        refresh = null,
        timeZone = DashboardZone.Device,
        variables = emptyList(),
        rows = listOf(Row(title = null, isCollapsed = false, repeat = null, panels = panels.toList())),
        isStarred = false,
        annotationRights = AnnotationRights(isAddingAllowed = true, isEditingAllowed = true, isDeletingAllowed = true),
    )
