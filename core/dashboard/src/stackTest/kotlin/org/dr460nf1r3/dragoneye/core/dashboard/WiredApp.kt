package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventExecution
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventQueries
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventReader
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelDetails
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelFill
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelLists
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelStates
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelSteps
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelWork
import org.dr460nf1r3.dragoneye.core.dashboard.execution.QueryPermits
import org.dr460nf1r3.dragoneye.core.dashboard.kept.SnapshotWriter
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardResolution
import org.dr460nf1r3.dragoneye.core.dashboard.variables.FilterValues
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableOffers
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.rule.RuleAlertListing
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.transform.panelTransformer
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaAccountSource
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaAnnotationSource
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaDashboardCatalog
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaPanelQueries
import org.dr460nf1r3.dragoneye.data.grafana.PublicFiles
import org.dr460nf1r3.dragoneye.data.loki.LokiVariables
import org.dr460nf1r3.dragoneye.data.prometheus.PrometheusVariables
import org.dr460nf1r3.dragoneye.data.prometheus.ProxyAlertStates
import org.dr460nf1r3.dragoneye.data.prometheus.ProxyRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeFeedReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRecentDashboardStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.CuttableConnection
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.Assert.assertEquals
import java.time.Clock
import java.time.ZoneId
import kotlin.time.TimeSource

/**
 * The real login, data sources and dashboard engine, wired like Hilt does it in the app. Only what needs Android is a
 * fake: the encrypted files, the certificate store, the permission for the local network and the log.
 */
internal class WiredApp private constructor(
    private val storage: FakeSealedStorage,
    val kept: FakeKeptStore,
    val connection: CuttableConnection,
) {
    private val clock = Clock.systemUTC()
    private val zone = DeviceZone(ZoneId::systemDefault)
    private val periods = DashboardPeriods(clock, zone, TimeSource.Monotonic)
    private val logger = FakeLogger()
    val authentication = stackAuthentication(connection, storage)
    private val threads = ParserThreads()
    private val calculations = CalculationThreads()
    private val sources =
        mapOf(
            "prometheus" to PrometheusVariables(authentication.http, threads),
            "loki" to LokiVariables(authentication.http, threads),
        )
    private val filters = FilterValues(sources)
    val sessions = authentication.sessions
    val rules: RuleSource = ProxyRuleSource(authentication.http, threads)
    val catalog: DashboardCatalog = GrafanaDashboardCatalog(authentication.http, threads)
    private val scope = CoroutineScope(SupervisorJob())
    val writer = KeptWriter(kept, scope)
    private val owners = FakeProfileOwners(sessions)
    private val results = PanelResults(periods, owners)
    private val offers = VariableOffers(catalog, sources, calculations)
    val editor: VariableEditor =
        LiveVariableEditor(offers = offers, filters = filters, periods = periods, threads = calculations)
    private val requests = PanelRequests(filters)
    private val work = PanelWork(calculations, logger)
    private val details = PanelDetails(requests, periods)
    private val queries = GrafanaPanelQueries(authentication.http, threads)
    val annotations: AnnotationSource = GrafanaAnnotationSource(authentication.http, threads, queries)
    private val permits = QueryPermits()
    private val answers =
        PanelAnswers(
            queries = queries,
            requests = requests,
            steps =
                PanelSteps(
                    transformer = panelTransformer(),
                    files = PublicFiles(authentication.http),
                    device = zone,
                    work = work,
                ),
            lists =
                PanelLists(
                    catalog = catalog,
                    alerts = RuleAlertListing(rules),
                    annotations = annotations,
                    feeds = FakeFeedReader(),
                    profiles = FakeProfileStore(),
                    recent = FakeRecentDashboardStore(),
                ),
            work = work,
        )
    private val snapshots = SnapshotWriter(writer = writer, results = results, periods = periods, requests = requests)
    private val states = PanelStates(answers, results)
    private val execution =
        PanelExecution(
            results = results,
            periods = periods,
            permits = permits,
            snapshots = snapshots,
            reader = states,
            fill = PanelFill(reader = states, results = results, periods = periods, requests = requests),
        )
    private val resolution =
        DashboardResolution(
            variables = VariableResolution(offers, filters, logger),
            accounts = GrafanaAccountSource(authentication.http, threads),
            periods = periods,
            threads = calculations,
            logger = logger,
        )
    val viewer: DashboardViewer =
        LiveDashboardViewer(
            opening = DashboardOpening(catalog = catalog, kept = kept, clock = clock, execution = execution),
            details = details,
            resolution = resolution,
            execution = execution,
            events =
                EventExecution(
                    reader =
                        EventReader(
                            queries = EventQueries(requests, details),
                            annotations = annotations,
                            alerts =
                                ProxyAlertStates(
                                    http = authentication.http,
                                    threads = threads,
                                    clock = clock,
                                    owners = owners,
                                ),
                            permits = permits,
                        ),
                    results = results,
                    snapshots = snapshots,
                    periods = periods,
                ),
            threads = calculations,
        )

    val reader: PanelReader =
        LivePanelReader(
            catalog = catalog,
            viewer = viewer,
            answers = answers,
            periods = periods,
            threads = calculations,
        )

    constructor() : this(FakeSealedStorage(), FakeKeptStore(), CuttableConnection())

    /** Signs in and loads the dashboard as the app shows it at the first look. */
    suspend fun openWithToken(
        profile: Profile,
        uid: String,
        window: TimeWindow? = null,
        selection: VariableSelection = VariableSelection(),
    ): ResolvedDashboard {
        assertEquals(LoginResult.SignedIn, sessions.signInWithToken(profile, TestStack.serviceToken))
        val dashboard = openLive(profile, uid)
        val resolved =
            viewer.resolve(
                profile = profile,
                dashboard = dashboard,
                selection = selection,
                window = window ?: dashboard.window,
            )
        return resolved.expectSuccess()
    }

    /** Does not wait for the first answer only, because the kept results can come before it. */
    suspend fun openLive(
        profile: Profile,
        uid: String,
    ): Dashboard {
        val reading = viewer.open(profile, uid).last()
        val dashboard = reading.last?.value as? OpenDashboard.Live
        return checkNotNull(dashboard) { "The stack gave $reading" }.dashboard
    }

    /** The next start of the app on the same phone. */
    fun restarted(): WiredApp = WiredApp(storage, kept, connection)
}
