package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeShortcutShelf
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStatSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.sessionsOf
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The classes of this module, wired as the app wires them. */
internal class SurfaceBench(
    state: SurfaceState = SurfaceState(),
) {
    private var now = NOW
    private val clock =
        object : Clock() {
            override fun instant(): Instant = now

            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: ZoneId) = this
        }
    val server = FakeAlertSource()
    val panels = FakeStatSource()
    val store = FakeSurfaceStore(state)
    val profiles = FakeProfileStore(HOME, OFFICE)
    val lock = FakeAppLockSettings()
    val logins = FakeSurfaceLogins()
    val display = FakeSurfaceDisplay()
    val work = FakeSurfaceWork()
    val shelf = FakeShortcutShelf()
    val dashboards = KnownDashboards(FakeProfileOwners(sessionsOf(HOME, OFFICE)))
    private val sources = SurfaceSources(store = store, profiles = profiles, lock = lock, logins = logins)
    val readings = SurfaceReadings(sources = sources, display = display, work = work, clock = clock)
    val alerts = ObservedAlertSource(server, setOf(readings))
    val refresh = SurfaceRefresh(sources = sources, alerts = alerts, stats = panels, readings = readings, clock = clock)
    private val follower =
        SurfaceFollower(
            sources = sources,
            dashboards = dashboards,
            readings = readings,
            outputs = SurfaceFollower.Outputs(display, shelf, work),
        )

    val state get() = store.state.value

    fun follow(scope: CoroutineScope): SurfaceBench {
        scope.launch { follower.follow() }
        return this
    }

    fun pass(minutes: Long) {
        now += Duration.ofMinutes(minutes)
    }
}
