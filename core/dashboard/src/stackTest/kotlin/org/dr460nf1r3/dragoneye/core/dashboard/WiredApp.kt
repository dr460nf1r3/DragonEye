package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardResolution
import org.dr460nf1r3.dragoneye.core.dashboard.variables.FilterValues
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableOffers
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.rule.RuleAlertListing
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
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import java.time.Clock
import java.time.ZoneId

/**
 * The real login, data sources and dashboard engine, wired like Hilt does it in the app. Only what needs Android is a
 * fake: the encrypted files, the certificate store, the permission for the local network and the log.
 */
internal class WiredApp private constructor(
    private val storage: FakeSealedStorage,
    val snapshots: FakeSnapshotStore,
    isConnected: Boolean,
) {
    private val clock = Clock.systemUTC()
    private val zone = DeviceZone(ZoneId::systemDefault)
    private val periods = DashboardPeriods(clock, zone)
    private val logger = FakeLogger()
    private val transport =
        Transport(
            if (isConnected) TestStack.client() else TestStack.disconnectedClient(),
            FakeTransportTrust(TestStack.trustManager),
            FakeLocalNetworkAccess(),
        )
    private val authentication =
        Authentication(transport = transport, storage = storage, clock = clock, logger = logger)
    private val threads = ParserThreads()
    private val calculations = CalculationThreads()
    private val sources =
        mapOf(
            "prometheus" to PrometheusVariables(authentication.http, threads),
            "loki" to LokiVariables(authentication.http, threads),
        )
    private val filters = FilterValues(sources)
    val sessions = authentication.sessions
    private val rules = ProxyRuleSource(authentication.http, threads)
    val catalog: DashboardCatalog = GrafanaDashboardCatalog(authentication.http, threads)
    private val offers = VariableOffers(catalog, sources, calculations)
    val editor: VariableEditor =
        LiveVariableEditor(offers = offers, filters = filters, periods = periods, threads = calculations)
    private val requests = PanelRequests(filters)
    private val work = PanelWork(calculations, logger)
    private val details = PanelDetails(requests, periods)
    private val queries = GrafanaPanelQueries(authentication.http, threads)
    private val results = PanelResults()
    private val permits = QueryPermits()
    private val writer = SnapshotWriter(snapshots, results)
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
                    feeds = FakeFeedReader(),
                    profiles = FakeProfileStore(),
                ),
            work = work,
        )
    val viewer: DashboardViewer =
        LiveDashboardViewer(
            opening = DashboardOpening(catalog, snapshots),
            details = details,
            resolution =
                DashboardResolution(
                    variables = VariableResolution(offers, filters, logger),
                    accounts = GrafanaAccountSource(authentication.http, threads),
                    periods = periods,
                    threads = calculations,
                    logger = logger,
                ),
            execution =
                PanelExecution(
                    answers = answers,
                    permits = permits,
                    snapshots = writer,
                    results = results,
                    periods = periods,
                ),
            events =
                EventExecution(
                    queries = EventQueries(requests, details),
                    annotations = GrafanaAnnotationSource(authentication.http, threads, queries),
                    alerts = ProxyAlertStates(authentication.http, threads, clock),
                    permits = permits,
                    snapshots = writer,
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

    constructor() : this(FakeSealedStorage(), FakeSnapshotStore(), isConnected = true)

    /** Signs in and loads the dashboard as the app shows it at the first look. */
    suspend fun openWithToken(
        profile: Profile,
        uid: String,
        window: TimeWindow? = null,
        selection: VariableSelection = VariableSelection(),
    ): ResolvedDashboard {
        assertEquals(LoginResult.SignedIn, sessions.signInWithToken(profile, TestStack.serviceToken))
        val live = viewer.open(profile, uid).expectSuccess() as OpenDashboard.Live
        val dashboard = live.dashboard
        val resolved =
            viewer.resolve(
                profile = profile,
                dashboard = dashboard,
                selection = selection,
                window = window ?: dashboard.window,
            )
        return resolved.expectSuccess()
    }

    /** The next start of the app, on the same phone but without a connection. */
    fun restartedWithoutConnection(): WiredApp = WiredApp(storage, snapshots, isConnected = false)
}
