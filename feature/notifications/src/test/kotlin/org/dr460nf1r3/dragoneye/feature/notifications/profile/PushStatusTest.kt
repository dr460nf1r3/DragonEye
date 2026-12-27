package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.NOW
import org.dr460nf1r3.dragoneye.feature.notifications.POLLED
import org.dr460nf1r3.dragoneye.feature.notifications.PUSHED
import org.dr460nf1r3.dragoneye.feature.notifications.RELAY_URL
import org.junit.Assert.assertEquals
import org.junit.Test

class PushStatusTest {
    private val registered =
        ProfileNotifications(relayUrl = RELAY_URL, way = PushWay.UNIFIED_PUSH, registeredAt = NOW)

    @Test
    fun `a profile without a relay polls`() {
        assertEquals(PushStatus.Polling(30), POLLED.pushStatus(ProfileNotifications(pollingMinutes = 30)))
    }

    @Test
    fun `a period that is too short shows the one that the app uses`() {
        assertEquals(PushStatus.Polling(15), POLLED.pushStatus(ProfileNotifications(pollingMinutes = 5)))
    }

    @Test
    fun `a choice to be quiet is more important than each problem`() {
        val off = registered.copy(choice = PushChoice.OFF, problem = PushProblem.UNREGISTERED)

        assertEquals(PushStatus.Off, PUSHED.pushStatus(off))
        assertEquals(PushStatus.Off, POLLED.copy(alertmanagerUid = null).pushStatus(off))
    }

    @Test
    fun `without a data source there are no alerts, also with a relay`() {
        assertEquals(PushStatus.NoAlertmanager, POLLED.copy(alertmanagerUid = null).pushStatus(ProfileNotifications()))
        assertEquals(PushStatus.NoAlertmanager, PUSHED.copy(alertmanagerUid = null).pushStatus(registered))
    }

    @Test
    fun `a registration counts when the relay accepted it`() {
        assertEquals(PushStatus.Registering, PUSHED.pushStatus(ProfileNotifications()))
        assertEquals(PushStatus.Registering, PUSHED.pushStatus(registered.copy(registeredAt = null)))
        assertEquals(PushStatus.Registered(PushWay.UNIFIED_PUSH, NOW), PUSHED.pushStatus(registered))
    }

    @Test
    fun `a registration with an earlier relay does not count`() {
        val moved = PUSHED.copy(relayUrl = "https://new.example.org")

        assertEquals(PushStatus.Registering, moved.pushStatus(registered))
        assertEquals(
            PushStatus.Failed(PushProblem.RELAY_REFUSED, lastRegistration = null),
            moved.pushStatus(registered.copy(problem = PushProblem.RELAY_REFUSED)),
        )
    }

    @Test
    fun `a problem keeps the time of the last registration`() {
        val failed = registered.copy(problem = PushProblem.RELAY_UNREACHABLE)

        assertEquals(PushStatus.Failed(PushProblem.RELAY_UNREACHABLE, NOW), PUSHED.pushStatus(failed))
    }
}
