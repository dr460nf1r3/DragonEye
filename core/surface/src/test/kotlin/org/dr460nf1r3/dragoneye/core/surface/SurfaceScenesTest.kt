package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent.Reason
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private const val ALERTS = 1
private const val STAT = 2
private const val CHART = 3

@OptIn(ExperimentalCoroutinesApi::class)
class SurfaceScenesTest {
    private val store =
        FakeSurfaceStore(
            SurfaceState(
                widgets = mapOf(ALERTS to HOME_ALERTS, STAT to HOME_CPU, CHART to HOME_CHART),
                alerts = mapOf(HOME.id to readAt(TWO_CRITICAL)),
                stats = mapOf(STAT to readAt(CPU)),
                charts = mapOf(CHART to readAt(CPU_CHART)),
            ),
        )
    private val profiles = FakeProfileStore(OFFICE, HOME)
    private val lock = FakeAppLockSettings()
    private val openAlerts = SurfaceDestination.Alerts(HOME.id)
    private val current = SurfaceContent.Current(TWO_CRITICAL, NOW)

    @Test
    fun `a widget without the app lock shows its value and its profile`() =
        runTest {
            val alerts = scenes().alerts(ALERTS, WidgetPlace.HOME_SCREEN).first()
            val stat = scenes().stat(STAT).first()

            assertEquals(SurfaceScene(HOME.name, current, openAlerts), alerts)
            assertEquals(
                SurfaceScene(
                    HOME.name,
                    SurfaceContent.Current(CPU, NOW),
                    SurfaceDestination.Dashboard(HOME.id, "nodes"),
                ),
                stat,
            )
        }

    @Test
    fun `a chart leads to its panel, and the app lock hides it`() =
        runTest {
            val panel = SurfaceDestination.PanelPage(HOME.id, "nodes", HOME_CHART.panel)
            val current = SurfaceContent.Current(CPU_CHART, NOW)
            assertEquals(SurfaceScene(HOME.name, current, panel), scenes().chart(CHART).first())

            lock.setEnabled(true)
            val locked = SurfaceContent.Missing(Reason.LOCKED)
            assertEquals(SurfaceScene(null, locked, panel), scenes().chart(CHART).first())
        }

    @Test
    fun `the lock screen shows the counts without the name of the profile`() =
        runTest {
            val scene = scenes().alerts(ALERTS, WidgetPlace.LOCK_SCREEN).first()

            assertEquals(SurfaceScene(null, current, openAlerts), scene)
        }

    @Test
    fun `the app lock hides the name and the stat panel but not the counts`() =
        runTest {
            lock.setEnabled(true)

            val alerts = scenes().alerts(ALERTS, WidgetPlace.HOME_SCREEN).first()
            val stat = scenes().stat(STAT).first()

            assertEquals(SurfaceScene(null, current, openAlerts), alerts)
            assertEquals(null, stat.profile)
            assertEquals(SurfaceContent.Missing(Reason.LOCKED), stat.content)
        }

    @Test
    fun `the tile shows the active profile without its name`() =
        runTest {
            assertEquals(SurfaceContent.Missing(Reason.WAITING), scenes().tile().first().content)

            profiles.activate(HOME.id)

            assertEquals(SurfaceScene(null, current, openAlerts), scenes().tile().first())
        }

    @Test
    fun `says why there is no value`() =
        runTest {
            profiles.save(HOME.copy(alertmanagerUid = null))
            assertEquals(Reason.NO_ALERTMANAGER, scenes().alertsReason(ALERTS))

            profiles.delete(HOME.id)
            assertEquals(Reason.NO_PROFILE, scenes().alertsReason(ALERTS))
            assertEquals(SurfaceContent.Missing(Reason.NO_PROFILE), scenes().stat(STAT).first().content)

            profiles.delete(OFFICE.id)
            assertEquals(SurfaceContent.Missing(Reason.NO_PROFILE), scenes().tile().first().content)
        }

    @Test
    fun `a widget with the choice of the other kind has no choice`() =
        runTest {
            assertEquals(Reason.NOT_CHOSEN, scenes().alertsReason(STAT))
            assertEquals(SurfaceContent.Missing(Reason.NOT_CHOSEN), scenes().stat(ALERTS).first().content)
        }

    @Test
    fun `a value on the screen becomes stale without a new reading`() =
        runTest {
            val shown = mutableListOf<SurfaceContent<AlertCounts>>()
            val collection = launch { scenes().alerts(ALERTS, WidgetPlace.HOME_SCREEN).collect { shown += it.content } }
            runCurrent()

            advanceTimeBy(Duration.ofMinutes(29).toMillis())
            assertEquals(listOf(current), shown)

            advanceTimeBy(Duration.ofMinutes(2).toMillis())
            assertEquals(listOf(current, SurfaceContent.Stale(TWO_CRITICAL, NOW, problem = null)), shown)
            collection.cancel()
        }

    private suspend fun SurfaceScenes.alertsReason(widget: Int): Reason? =
        (alerts(widget, WidgetPlace.HOME_SCREEN).first().content as? SurfaceContent.Missing)?.reason

    private fun TestScope.scenes() =
        SurfaceScenes(
            SurfaceSources(store = store, profiles = profiles, lock = lock, logins = FakeProfileLogins()),
            TestClock { NOW.plusMillis(currentTime) },
        )

    private class TestClock(
        private val now: () -> Instant,
    ) : Clock() {
        override fun instant(): Instant = now()

        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this
    }
}
