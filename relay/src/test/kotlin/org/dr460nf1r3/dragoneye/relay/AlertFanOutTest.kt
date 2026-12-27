package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class AlertFanOutTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val logger = FakeLogger()
    private val alerts = listOf(firing("Disk", minutesAgo = 1), firing("Load", minutesAgo = 9).resolved(minutesAgo = 0))
    private val fcm = PushEndpoint.Fcm("fid")

    @Test
    fun `each device gets the fingerprints through its push service`() {
        val unifiedPush = FakePushSender()
        val google = FakePushSender(way = PushWay.FCM)
        fanOut(unifiedPush, google) { devices ->
            devices.save(PHONE, SUBSCRIPTION, NOW)
            devices.save(TABLET, fcm, NOW)
            send(alerts)
        }

        assertEquals(listOf(SUBSCRIPTION to messageFor(PHONE)), unifiedPush.sent)
        assertEquals(listOf(fcm to messageFor(TABLET)), google.sent)
    }

    @Test
    fun `one device that does not answer does not stop the others`() {
        val broken = FakePushSender(PushResult.Later(null))
        val google = FakePushSender(way = PushWay.FCM)
        fanOut(broken, google) { devices ->
            devices.save(TABLET, SUBSCRIPTION, NOW)
            devices.save(PHONE, fcm, NOW)
            send(alerts)
            testScheduler.advanceTimeBy(delayTimeMillis = 1_000)

            assertEquals(1, broken.sent.size)
            assertEquals(1, google.sent.size)
        }
    }

    @Test
    fun `tries again with longer pauses and then stops`() {
        val sender = FakePushSender(PushResult.Later(null))
        val milliseconds =
            fanOut(sender) { devices ->
                devices.save(PHONE, SUBSCRIPTION, NOW)
                send(alerts)
            }

        assertEquals(7, sender.sent.size)
        assertEquals("10 + 20 + 40 + 80 + 160 + 320 seconds", 630_000L, milliseconds)
        assertEquals(1, logger.lines.size)
    }

    @Test
    fun `waits as long as the push service wants and not for hours`() {
        val patient = FakePushSender(PushResult.Later(Duration.ofMinutes(2)), PushResult.Delivered)
        assertEquals(120_000L, fanOut(patient) { it.saveAndSend(this) })
        assertEquals(2, patient.sent.size)

        val closed = FakePushSender(PushResult.Later(Duration.ofHours(2)))
        assertEquals(0L, fanOut(closed) { it.saveAndSend(this) })
        assertEquals(1, closed.sent.size)
    }

    @Test
    fun `forgets a device whose endpoint is gone`() {
        fanOut(FakePushSender(PushResult.Gone)) { it.saveAndSend(this) }

        devices(folder.root.toPath()) { assertEquals(emptyList<Device>(), it.all()) }
    }

    @Test
    fun `keeps a device that the push service refuses`() {
        val sender = FakePushSender(PushResult.Refused(403))
        fanOut(sender) { it.saveAndSend(this) }

        assertEquals(1, sender.sent.size)
        devices(folder.root.toPath()) { assertEquals(1, it.count()) }
    }

    /** The user can sign out while the push service is down. */
    @Test
    fun `sends nothing to a device that left`() {
        val sender = FakePushSender(PushResult.Later(null))
        fanOut(sender) { devices ->
            devices.saveAndSend(this)
            testScheduler.advanceTimeBy(delayTimeMillis = 5_000)
            devices.remove(PHONE)
        }

        assertEquals(1, sender.sent.size)
    }

    @Test
    fun `the log has no endpoint and no alert`() {
        val answers = listOf(PushResult.Gone, PushResult.Refused(400), PushResult.Later(null))
        answers.forEach { answer -> fanOut(FakePushSender(answer)) { it.saveAndSend(this) } }

        assertEquals(3, logger.lines.size)
        listOf("example", SUBSCRIPTION.auth, "Disk", PHONE.value).forEach { assertFalse(it, it in "${logger.lines}") }
    }

    private suspend fun DeviceStore.saveAndSend(scene: Scene) {
        save(PHONE, SUBSCRIPTION, NOW)
        scene.send(alerts)
    }

    private fun messageFor(device: DeviceId) =
        PushMessage(device, firing = listOf(Fingerprint("print-Disk")), resolved = listOf(Fingerprint("print-Load")))

    private fun fanOut(
        vararg senders: PushSender,
        test: suspend Scene.(DeviceStore) -> Unit,
    ): Long {
        var time = 0L
        runTest {
            DeviceStore(folder.root.toPath().resolve("relay.db"), testDispatcher()).use { devices ->
                Scene(this, AlertFanOut(devices = devices, senders = senders.toList(), scope = this, logger = logger))
                    .test(devices)
                testScheduler.advanceUntilIdle()
                time = currentTime
            }
        }
        return time
    }

    private fun TestScope.testDispatcher() = StandardTestDispatcher(testScheduler)

    private class Scene(
        scope: TestScope,
        private val fanOut: AlertFanOut,
    ) {
        val testScheduler = scope.testScheduler

        fun send(alerts: List<WebhookMessage.Alert>) {
            fanOut.send(alerts)
        }
    }
}
