package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelFill
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.kept.SnapshotWriter
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaDashboardCatalog
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaPanelQueries
import org.dr460nf1r3.dragoneye.data.prometheus.ProxyLabelQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.stackTransport
import org.junit.Assert.assertEquals
import java.time.Clock
import java.time.ZoneId

/**
 * The real login, data sources and dashboard engine, wired like Hilt does it in the app. Only what needs Android is a
 * fake: the encrypted files, the certificate store, the permission for the local network and the log.
 */
internal class WiredApp private constructor(
    private val storage: FakeSealedStorage,
    val kept: FakeKeptStore,
    isConnected: Boolean,
) {
    private val clock = Clock.systemUTC()
    private val periods = DashboardPeriods(clock, DeviceZone(ZoneId::systemDefault))
    private val logger = FakeLogger()
    private val transport =
        stackTransport(if (isConnected) TestStack.client() else TestStack.disconnectedClient())
    private val authentication =
        Authentication(transport = transport, storage = storage, clock = clock, logger = logger)
    private val threads = ParserThreads()
    val sessions = authentication.sessions
    val catalog: DashboardCatalog = GrafanaDashboardCatalog(authentication.http, threads)
    private val scope = CoroutineScope(SupervisorJob())
    val writer = KeptWriter(kept, scope)
    private val results = PanelResults()
    private val answers = PanelAnswers(GrafanaPanelQueries(authentication.http, threads), results)
    private val snapshots = SnapshotWriter(writer, results, periods)
    private val execution =
        PanelExecution(
            answers = answers,
            fill = PanelFill(answers = answers, results = results, snapshots = snapshots, periods = periods),
            snapshots = snapshots,
            results = results,
            periods = periods,
        )
    val viewer: DashboardViewer =
        LiveDashboardViewer(
            opening = DashboardOpening(catalog = catalog, kept = kept, clock = clock, execution = execution),
            variables = VariableResolution(ProxyLabelQueries(authentication.http, threads), catalog, logger),
            execution = execution,
            periods = periods,
            threads = CalculationThreads(),
        )

    constructor() : this(FakeSealedStorage(), FakeKeptStore(), isConnected = true)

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

    /** The next start of the app, on the same phone but without a connection. */
    fun restartedWithoutConnection(): WiredApp = WiredApp(storage, kept, isConnected = false)
}
