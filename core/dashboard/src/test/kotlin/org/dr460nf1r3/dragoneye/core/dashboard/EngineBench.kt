package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventExecution
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventQueries
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelDetails
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelLists
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelSteps
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelWork
import org.dr460nf1r3.dragoneye.core.dashboard.execution.QueryPermits
import org.dr460nf1r3.dragoneye.core.dashboard.execution.SnapshotWriter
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
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardResolution
import org.dr460nf1r3.dragoneye.core.dashboard.variables.FilterValues
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableOffers
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListing
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertStateSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeFeedReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeGrafanaFiles
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelTransformer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSourceVariables
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant
import kotlin.time.Duration

internal val START: Instant = Instant.parse("2026-12-26T12:00:00Z")
internal val LAST_HOUR = TimeWindow(from = "now-1h", to = "now")

/** The engine with fakes at its borders. Its clock moves with the virtual time of the test. */
internal class EngineBench(
    test: TestScope,
    val snapshots: FakeSnapshotStore = FakeSnapshotStore(),
    threads: CalculationThreads = CalculationThreads(StandardTestDispatcher(test.testScheduler)),
) {
    val catalog = FakeDashboardCatalog()
    val panels = FakePanelQueries()
    val source = FakeSourceVariables()
    val logger = FakeLogger()
    val accounts = FakeAccountSource(Outcome.Failure(StackError.NotFound))
    val zone = FakeDeviceZone()
    val annotations = FakeAnnotationSource()
    val alerts = FakeAlertStateSource()
    val transformer = FakePanelTransformer()
    val alertLists = FakeAlertListing()
    val feeds = FakeFeedReader()
    val profiles = FakeProfileStore(SAMPLE_PROFILE)
    val files = FakeGrafanaFiles()
    private val periods = DashboardPeriods(SchedulerClock(test), zone)
    private val sources = mapOf("prometheus" to source, "loki" to source)
    private val filters = FilterValues(sources)
    val requests = PanelRequests(filters)
    private val work = PanelWork(threads, logger)
    private val panelAnswers =
        PanelAnswers(
            queries = panels,
            requests = requests,
            steps = PanelSteps(transformer = transformer, files = files, device = zone, work = work),
            lists = PanelLists(catalog = catalog, alerts = alertLists, feeds = feeds, profiles = profiles),
            work = work,
        )
    private val details = PanelDetails(requests, periods)
    private val permits = QueryPermits()
    private val results = PanelResults()
    private val writer = SnapshotWriter(snapshots, results)
    val viewer: DashboardViewer =
        LiveDashboardViewer(
            opening = DashboardOpening(catalog, snapshots),
            details = details,
            resolution =
                DashboardResolution(
                    variables = VariableResolution(VariableOffers(catalog, sources, threads), filters, logger),
                    accounts = accounts,
                    periods = periods,
                    threads = threads,
                    logger = logger,
                ),
            execution =
                PanelExecution(
                    answers = panelAnswers,
                    permits = permits,
                    snapshots = writer,
                    results = results,
                    periods = periods,
                ),
            events =
                EventExecution(
                    queries = EventQueries(requests, details),
                    annotations = annotations,
                    alerts = alerts,
                    permits = permits,
                    snapshots = writer,
                    periods = periods,
                ),
            threads = threads,
        )

    val editor: VariableEditor =
        LiveVariableEditor(
            offers = VariableOffers(catalog, sources, threads),
            filters = filters,
            periods = periods,
            threads = threads,
        )

    val reader: PanelReader =
        LivePanelReader(
            catalog = catalog,
            viewer = viewer,
            answers = panelAnswers,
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
        sourceTypes = listOf("prom", "other", "uid-1", "uid-2").associateWith { "prometheus" },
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
