package org.dr460nf1r3.dragoneye.feature.dashboards

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.sin

internal const val UID = "node"
internal val NOW: Instant = Instant.parse("2026-03-10T12:00:00Z")
internal val UTC: ZoneId = ZoneId.of("UTC")
internal val LAST_3_HOURS = TimeWindow(from = "now-3h", to = "now")
internal val RANGE = TimeRange(start = NOW - Duration.ofHours(3), end = NOW)
internal val SIGNED_IN = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = null, email = null))
internal val LEGEND = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())
internal val LAST_VALUE =
    ReduceOptions(
        calculation = Calculation.Standard.LAST_NOT_NULL,
        isShowingAllValues = false,
        limit = null,
        fields = null,
    )
internal val STAT =
    PanelContent.Stat(
        reduce = LAST_VALUE,
        orientation = PanelContent.Orientation.AUTO,
        textMode = PanelContent.TextMode.AUTO,
        colorMode = PanelContent.Stat.ColorMode.VALUE,
        hasSparkline = true,
    )
internal val GAUGE =
    PanelContent.Gauge(
        reduce = LAST_VALUE,
        orientation = PanelContent.Orientation.AUTO,
        hasThresholdMarkers = true,
        hasThresholdLabels = false,
    )
internal val TIMELINE =
    PanelContent.StateTimeline(
        isMergingEqualValues = true,
        valueVisibility = PanelContent.StateTimeline.ValueVisibility.AUTO,
        legend = LEGEND,
    )
internal val UNSUPPORTED = PanelContent.Unsupported("acme-map", PanelContent.Unsupported.Reason.EXTERNAL_PLUGIN)
internal val PERCENT =
    FieldOptions(
        unit = "percent",
        min = 0.0,
        max = 100.0,
        thresholds =
            Thresholds(
                mode = Thresholds.Mode.ABSOLUTE,
                steps =
                    listOf(
                        Thresholds.Step(start = null, color = "green"),
                        Thresholds.Step(start = 70.0, color = "yellow"),
                        Thresholds.Step(start = 90.0, color = "red"),
                    ),
            ),
    )

private val QUERY =
    Target(
        refId = "A",
        sourceUid = "prometheus",
        expression = "up",
        legend = null,
        isInstant = false,
        isRange = true,
        format = "time_series",
        minStep = null,
        model = JsonObject(emptyMap()),
    )

internal fun panel(
    key: String,
    title: String = key,
    grid: GridPosition = GridPosition(x = 0, y = 0, width = 24, height = 8),
    content: PanelContent = PanelContent.TimeSeries(LEGEND),
    options: FieldOptions = FieldOptions(),
) = Panel(
    key = PanelKey(key),
    title = title,
    description = null,
    grid = grid,
    targets = listOf(QUERY),
    query = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null),
    fields = FieldRules(defaults = options, overrides = emptyList()),
    repeat = null,
    scope = VariableSelection(),
    transformations = emptyList(),
    content = content,
)

internal fun row(
    vararg panels: Panel,
    title: String? = null,
    isCollapsed: Boolean = false,
) = Row(title = title, isCollapsed = isCollapsed, repeat = null, panels = panels.toList())

internal fun dashboard(
    vararg rows: Row,
    title: String = "Node overview",
    isStarred: Boolean = true,
) = Dashboard(
    uid = UID,
    title = title,
    window = LAST_3_HOURS,
    refresh = null,
    timeZone = DashboardZone.Fixed("UTC"),
    variables = emptyList(),
    rows = rows.toList(),
    isStarred = isStarred,
)

internal fun resolved(
    dashboard: Dashboard,
    vararg variables: ResolvedVariable,
) = ResolvedDashboard(dashboard = dashboard, variables = variables.toList(), rows = dashboard.rows)

internal fun summary(
    uid: String,
    title: String = uid,
    folder: String? = null,
    isStarred: Boolean = false,
    tags: List<String> = emptyList(),
) = DashboardSummary(uid = uid, title = title, folder = folder, tags = tags, isStarred = isStarred)

internal fun snapshot(
    dashboard: Dashboard,
    panels: Map<PanelKey, PanelData> = emptyMap(),
    takenAt: Instant = NOW,
) = DashboardSnapshot(
    takenAt = takenAt,
    resolved = resolved(dashboard),
    window = dashboard.window,
    range = RANGE,
    panels = panels.mapValues { (_, data) -> SnapshotPanel(data, RANGE, takenAt) },
)

/** What the phone has of a dashboard, at the time [readAt]. */
internal fun keptDashboard(
    uid: String,
    readAt: Instant,
) = KeptEntry(
    kind = KEPT_DASHBOARD,
    id = uid,
    value = Dated(snapshot(dashboard()), readAt),
    title = uid,
)

/** One series with a sample each three minutes. */
internal fun data(
    name: String = "node-1",
    middle: Double = 50.0,
): PanelData {
    val times = List(61) { (RANGE.start + Duration.ofMinutes(it * 3L)).toEpochMilli() }
    val values = List(61) { middle + middle / 4 * sin(it / 6.0) }
    val fields =
        listOf(
            Field(name = "Time", labels = emptyMap(), displayName = null, column = Column.Times(times)),
            Field(name = name, labels = emptyMap(), displayName = null, column = Column.Numbers(values)),
        )
    return PanelData(frames = listOf(Frame(refId = "A", name = null, fields = fields)), errors = emptyMap())
}

internal fun ready(
    name: String = "node-1",
    middle: Double = 50.0,
    range: TimeRange = RANGE,
) = PanelState.Ready(data(name, middle), range, readAt = range.end)

/** Compares the values, because a state is only equal to itself. */
internal fun assertShows(
    expected: PanelState.Ready,
    answer: PanelState.Ready?,
) = assertEquals(expected.data to expected.range, answer?.run { data to range })

internal fun customVariable(
    name: String,
    options: List<String>,
    chosen: List<String> = options.take(1),
    isMulti: Boolean = false,
    label: String? = null,
): ResolvedVariable {
    val variable =
        Variable.Custom(
            name = name,
            label = label,
            isHidden = false,
            saved = null,
            options = options.map(::option),
            choice = Variable.Choice(isMulti = isMulti, hasAll = isMulti, allValue = null),
        )
    return ResolvedVariable(variable, variable.options, VariableValue.Chosen(chosen.map(::option)))
}

internal fun option(text: String) = VariableOption(text = text, value = text)
