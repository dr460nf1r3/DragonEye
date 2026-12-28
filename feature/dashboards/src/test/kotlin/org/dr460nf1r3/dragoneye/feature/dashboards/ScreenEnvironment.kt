package org.dr460nf1r3.dragoneye.feature.dashboards

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.FeedPermissions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationDesk
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkSearch
import org.dr460nf1r3.dragoneye.feature.dashboards.list.DashboardListViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.list.KeptDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnections
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardLoader
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardSources
import org.dr460nf1r3.dragoneye.feature.dashboards.open.KeptChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PhoneTime
import org.dr460nf1r3.dragoneye.feature.dashboards.open.StarredDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.VariableControls
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationEditor
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChoiceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeGrafanaFiles
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeVariableEditor
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Clock
import java.time.ZoneOffset

/** The view models of one run of the app, on top of the fakes. */
internal class ScreenEnvironment(
    val profiles: FakeProfileStore = FakeProfileStore(SAMPLE_PROFILE),
) {
    val viewer = FakeDashboardViewer()
    val catalog = FakeDashboardCatalog()
    val snapshots = FakeSnapshotStore()
    val choices = FakeChoiceStore()
    val variableEditor = FakeVariableEditor()
    val sessions = FakeSessions().apply { setState(SAMPLE_PROFILE.id, SIGNED_IN) }
    val device = FakeDeviceZone(UTC)
    val files = FakeGrafanaFiles()
    val editor = FakeAnnotationEditor()
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val feed = PanelFeed(viewer)
    private var open = OpenDashboards()
    private var stars = StarredDashboards(catalog, snapshots)

    fun serve(dashboard: Dashboard) {
        viewer.opened = Outcome.Success(OpenDashboard.Live(dashboard))
    }

    /** Android ended the process, so only the saved state is left. */
    fun endProcess() {
        open = OpenDashboards()
        stars = StarredDashboards(catalog, snapshots)
    }

    fun shared() = open.find(UID, SavedStateHandle())

    fun list() =
        DashboardListViewModel(
            own = profiles.own(sessions),
            sessions = sessions,
            catalog = catalog,
            kept = KeptDashboards(snapshots, clock),
            stars = stars,
        )

    fun dashboard(
        saved: SavedStateHandle = SavedStateHandle(),
        start: DashboardStart = DashboardStart(),
    ) = DashboardViewModel(
        key = DashboardKey(UID, start),
        saved = saved,
        connections = connections(),
        feed = feed,
        links = LinkSearch(catalog),
        editor = editor,
    )

    fun panel(
        key: String,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = FullScreenPanelViewModel(
        screen = FullScreenPanelKey(uid = UID, panel = key),
        saved = saved,
        connections = connections(),
        feed = feed,
        search = LinkSearch(catalog),
        services = AnnotationDesk.Services(editor, sessions),
    )

    private fun connections() =
        DashboardConnections(
            open = open,
            loader =
                DashboardLoader(
                    viewer = viewer,
                    own = profiles.own(sessions),
                    sessions = sessions,
                    choices = KeptChoices(choices),
                ),
            stars = stars,
            variables = VariableControls(KeptChoices(choices), variableEditor),
            time = PhoneTime(clock, device),
            sources = DashboardSources(files, FeedPermissions(profiles)),
        )
}

/** What the app stored about the variables. */
internal fun ScreenEnvironment.kept(): VariableSelection? = runBlocking { choices.read(SAMPLE_PROFILE.id, UID) }

internal fun ScreenEnvironment.keptValues(): Map<String, VariableValue> = kept()?.values.orEmpty()

/** The dashboard of the last query. */
internal val FakeDashboardViewer.lastDashboard: ResolvedDashboard
    get() = views.last().resolved
