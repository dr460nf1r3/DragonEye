package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import org.dr460nf1r3.dragoneye.core.surface.SurfaceRefresh
import org.dr460nf1r3.dragoneye.core.surface.SurfaceSources
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private val WITH_RELAY = HOME.copy(alertmanagerUid = "alertmanager")

/** The notifier and the surfaces of the app at one server. */
class PushToSurfacesTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-27T06:00:00Z"), ZoneOffset.UTC)
    private val server = FakeAlertSource()
    private val store = FakeSurfaceStore(SurfaceState(widgets = mapOf(1 to WidgetChoice.Alerts(WITH_RELAY.id))))
    private val sources =
        SurfaceSources(
            store = store,
            profiles = FakeProfileStore(WITH_RELAY),
            lock = FakeAppLockSettings(),
            logins = FakeProfileLogins(),
        )
    private val readings =
        SurfaceReadings(sources = sources, display = FakeSurfaceDisplay(), work = FakeSurfaceWork(), clock = clock)
    private val source = ObservedAlertSource(server, setOf(readings))
    private val push =
        PushModule.notifier(
            source = source,
            shown =
                ShownNotifications(
                    store = FakeNotificationStore(),
                    display = FakeNotificationDisplay(),
                    profiles = FakeProfileStore(WITH_RELAY),
                    isSignedIn = { true },
                ),
            clock = clock,
            investigations = FakeInvestigationStore(),
            listener = { _, _ -> },
        )
    private val refresh =
        SurfaceRefresh(
            sources = sources,
            alerts = source,
            panels = FakePanelSource(),
            readings = readings,
            clock = clock,
        )

    @Test
    fun `the surfaces show the counts of a push and do not ask the server again`() =
        runTest {
            fires("DiskFull")
            push.refresh(WITH_RELAY)
            assertEquals(criticals(1), shown())

            fires("PaymentDown")
            refresh.refresh()

            assertEquals("the surfaces asked the server", criticals(1), shown())
        }

    @Test
    fun `without a push the surfaces ask the server`() =
        runTest {
            fires("DiskFull")

            refresh.refresh()

            assertEquals(criticals(1), shown())
        }

    private suspend fun shown() =
        store.state
            .first()
            .alerts[WITH_RELAY.id]
            ?.last
            ?.value

    private fun criticals(count: Int) = AlertCounts(mapOf(AlertSeverity.CRITICAL to count))

    private fun fires(name: String) {
        val group = groupOf(name)
        server.alerts += group.alerts
        server.groups += group
    }
}
