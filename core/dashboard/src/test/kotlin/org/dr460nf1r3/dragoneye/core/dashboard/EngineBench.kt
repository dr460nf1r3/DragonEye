package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelLists
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelWork
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListing
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeFeedReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeGrafanaFiles
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLabelQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelTransformer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant
import kotlin.time.Duration

internal val START: Instant = Instant.parse("2026-12-26T12:00:00Z")
internal val LAST_HOUR = TimeWindow(from = "now-1h", to = "now")

/** The engine with fakes at its borders. Its clock moves with the virtual time of the test. */
internal class EngineBench(
    test: TestScope,
) {
    val catalog = FakeDashboardCatalog()
    val panels = FakePanelQueries()
    val labels = FakeLabelQueries { Outcome.Success(emptyList()) }
    val snapshots = FakeSnapshotStore()
    val logger = FakeLogger()
    val zone = FakeDeviceZone()
    val transformer = FakePanelTransformer()
    val alerts = FakeAlertListing()
    val feeds = FakeFeedReader()
    val profiles = FakeProfileStore(SAMPLE_PROFILE)
    val files = FakeGrafanaFiles()
    private val threads = CalculationThreads(StandardTestDispatcher(test.testScheduler))
    val panelAnswers =
        PanelAnswers(
            queries = panels,
            transformer = transformer,
            lists = PanelLists(catalog = catalog, alerts = alerts, feeds = feeds, profiles = profiles),
            files = files,
            device = zone,
            work = PanelWork(threads, logger),
        )
    private val periods = DashboardPeriods(SchedulerClock(test), zone)
    val viewer: DashboardViewer =
        LiveDashboardViewer(
            catalog = catalog,
            snapshots = snapshots,
            variables = VariableResolution(labels, catalog, logger),
            execution =
                PanelExecution(
                    answers = panelAnswers,
                    snapshots = snapshots,
                    results = PanelResults(),
                    periods = periods,
                ),
            periods = periods,
            threads = threads,
        )

    suspend fun resolve(
        dashboard: Dashboard,
        selection: VariableSelection = VariableSelection(),
        window: TimeWindow = LAST_HOUR,
        earlier: EarlierResolution? = null,
    ): ResolvedDashboard =
        resolution(dashboard = dashboard, selection = selection, window = window, earlier = earlier)
            .let { it as Outcome.Success }
            .value

    suspend fun resolution(
        dashboard: Dashboard,
        selection: VariableSelection = VariableSelection(),
        window: TimeWindow = LAST_HOUR,
        earlier: EarlierResolution? = null,
    ): Outcome<ResolvedDashboard> =
        viewer.resolve(
            profile = SAMPLE_PROFILE,
            dashboard = dashboard,
            selection = selection,
            window = window,
            earlier = earlier,
        )
}

internal fun dashboard(
    vararg rows: Row,
    variables: List<Variable> = emptyList(),
    isStarred: Boolean = false,
): Dashboard =
    Dashboard(
        uid = "node",
        title = "Node",
        window = LAST_HOUR,
        refresh = null,
        timeZone = DashboardZone.Device,
        variables = variables,
        rows = rows.toList(),
        isStarred = isStarred,
    )

internal fun viewOf(
    resolved: ResolvedDashboard,
    vararg keys: String,
    refresh: Duration? = null,
    width: Int = 1_000,
): DashboardView =
    DashboardView(
        profile = SAMPLE_PROFILE,
        resolved = resolved,
        window = LAST_HOUR,
        refresh = refresh,
        widths = keys.associate { PanelKey(it) to width },
    )

internal fun periodOf(
    start: Instant,
    end: Instant,
): TimeRange = TimeRange(start = start, end = end)
