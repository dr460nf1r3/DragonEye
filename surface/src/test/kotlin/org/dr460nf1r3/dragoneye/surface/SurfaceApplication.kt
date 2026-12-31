package org.dr460nf1r3.dragoneye.surface

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceFollower
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import org.dr460nf1r3.dragoneye.core.surface.SurfaceRefresh
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.SurfaceSources
import org.dr460nf1r3.dragoneye.surface.setup.ChosenWidgets
import org.dr460nf1r3.dragoneye.surface.setup.PanelSetup
import org.dr460nf1r3.dragoneye.surface.setup.SetupEntryPoint
import org.dr460nf1r3.dragoneye.surface.setup.WidgetSetupViewModel
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText
import org.dr460nf1r3.dragoneye.surface.widget.WidgetPanelSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChoiceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeShortcutShelf
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeVariableEditor
import org.dr460nf1r3.dragoneye.testing.fakes.sessionsOf
import java.time.Clock
import java.time.ZoneOffset

/** Has the entry point as the app of Hilt has it, so Android and WorkManager create the classes in their usual way. */
internal class SurfaceApplication :
    Application(),
    GeneratedComponentManager<SurfaceApplication.Graph> {
    val graph by lazy { Graph(this) }

    override fun generatedComponent(): Graph = graph

    /** The real classes of the module with a server and settings that the test controls. */
    class Graph(
        application: Application,
    ) : SurfaceEntryPoint,
        SetupEntryPoint,
        GeneratedComponent {
        val server = FakeAlertSource()
        val profiles = FakeProfileStore(HOME, OFFICE)
        val lock = FakeAppLockSettings()
        private val appearance = FakeAppearanceSettings()
        val catalog = FakeDashboardCatalog()
        val panels = FakePanelReader()
        val dashboards = KnownDashboards(FakeProfileOwners(sessionsOf(HOME, OFFICE)))
        val shelf = FakeShortcutShelf()
        private val store = FakeSurfaceStore()
        private val display = FakeSurfaceDisplay()
        private val work = FakeSurfaceWork()
        private val gate = FakeGate()
        private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
        private val sources =
            SurfaceSources(store = store, profiles = profiles, lock = lock, logins = FakeProfileLogins())
        private val readings = SurfaceReadings(sources = sources, display = display, work = work, clock = clock)
        private val alerts = ObservedAlertSource(server, setOf(readings))
        private val refresh =
            SurfaceRefresh(
                sources = sources,
                alerts = alerts,
                panels = WidgetPanelSource(panels),
                readings = readings,
                clock = clock,
            )
        private val links = FakeLinks(application)
        private val text = SurfaceText(application, clock)

        override fun surfaceStore() = store

        override fun scenes() = SurfaceScenes(sources, clock)

        override fun refresh() = refresh

        override fun follower() =
            SurfaceFollower(
                sources = sources,
                dashboards = dashboards,
                readings = readings,
                outputs = SurfaceFollower.Outputs(display, shelf, work),
            )

        override fun display() = display

        override fun surfaceWork() = work

        override fun surfaceLinks() = links

        override fun text() = text

        override fun clock(): Clock = clock

        override fun logger() = FakeLogger()

        override fun viewModel() =
            WidgetSetupViewModel(
                profiles = profiles,
                lock = lock,
                catalog = catalog,
                panels = PanelSetup(reader = panels, choices = FakeChoiceStore(), editor = FakeVariableEditor()),
                widgets = ChosenWidgets(store, display, work),
            )

        override fun gate() = gate

        override fun appearance() = appearance
    }
}
