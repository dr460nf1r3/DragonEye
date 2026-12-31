package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.completion.LogqlCompletion
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries
import org.dr460nf1r3.dragoneye.core.queryview.QueryPeriods
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePromqlCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

internal val CONSOLE_NOW: Instant = Instant.parse("2026-12-27T12:00:00Z")
internal val CONSOLE_RANGE = TimeRange(start = CONSOLE_NOW.minusSeconds(3600), end = CONSOLE_NOW)
internal const val CONSOLE_WIDTH = 700

/** The view model on top of the fakes. The panel engine answers when the test calls [answer]. */
internal class ConsoleEnvironment(
    profile: Profile = SAMPLE_PROFILE,
) {
    private val clock = Clock.fixed(CONSOLE_NOW, ZoneOffset.UTC)
    private val periods = QueryPeriods(clock, FakeDeviceZone(ZoneOffset.UTC))
    val sessions = FakeSessions()
    val profiles = FakeProfileStore(profile)
    val viewer = FakeDashboardViewer()
    val logs = FakeQueryLogStore()
    val prefilled = FakePrefilledWrites()
    val catalog =
        FakePromqlCatalog().apply {
            metrics["node_load1"] = MetricMetadata(type = "gauge", help = "1m load average.")
            metrics["node_load5"] = MetricMetadata(type = "gauge", help = "5m load average.")
            labels["job"] = listOf("node", "prometheus")
        }

    /** The labels for LogQL. */
    val loki =
        FakeLogSource().apply {
            val stream = LogStream(mapOf("app" to "web", "job" to "node"))
            stored += LogLine(time = CONSOLE_NOW.minusSeconds(60), text = "", stream = stream)
        }

    fun open(
        query: ConsoleQuery? = null,
        saved: SavedStateHandle = SavedStateHandle(),
        names: PromqlCatalog = catalog,
        prefill: Prefill<String>? = null,
    ) = ConsoleViewModel(
        key = ConsoleKey(query, prefill),
        saved = saved,
        own = profiles.own(sessions),
        kept = KeptQueries(logs, clock, prefilled),
        runs = QueryRuns(Console(viewer), periods),
        search =
            SuggestionSearch(
                promql = PromqlCompletion(names, FakeProfileOwners()),
                logql = LogqlCompletion(loki),
                logs = logs,
                periods = periods,
            ),
    )

    fun answer(state: PanelState) {
        viewer.panelStates.value = mapOf(PanelKey("console") to state)
    }

    fun forgetAnswer() {
        viewer.panelStates.value = emptyMap()
    }

    suspend fun save(vararg queries: QueryLog.Saved) {
        logs.update(SAMPLE_PROFILE.id) { it.copy(saved = queries.toList()) }
    }
}

internal fun ready(vararg frames: Frame) =
    PanelState.Ready(PanelData(frames.toList(), emptyMap()), CONSOLE_RANGE, readAt = CONSOLE_RANGE.end)

/** The answer of an instant query: one row for each series. */
internal val CONSOLE_TABLE =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                field("Time", Column.Times(List(3) { CONSOLE_NOW.toEpochMilli() })),
                field("instance", Column.Texts(listOf("web-1:9100", "web-2:9100", "db-1:9100"))),
                field("job", Column.Texts(listOf("node", "node", "node"))),
                field("Value", Column.Numbers(listOf(1.0, 0.0, 1.0))),
            ),
    )

internal fun series(
    name: String,
    values: (Int) -> Double,
) = Frame(
    refId = "A",
    name = name,
    fields =
        listOf(
            field("Time", Column.Times(List(61) { CONSOLE_RANGE.start.plusSeconds(it * 60L).toEpochMilli() })),
            Field(
                name = "Value",
                labels = mapOf("instance" to name),
                displayName = name,
                column = Column.Numbers(List(61, values)),
            ),
        ),
)

internal fun field(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)
