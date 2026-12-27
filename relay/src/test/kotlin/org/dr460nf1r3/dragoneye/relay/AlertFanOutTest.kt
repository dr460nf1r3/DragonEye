package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertTrue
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

    /** A row that an older relay stored can have an endpoint that the HTTP client cannot use. */
    @Test
    fun `a sender that fails does not stop the others`() {
        listOf(IllegalArgumentException("port out of range:99999"), StackOverflowError()).forEach { failure ->
            val google = FakePushSender(way = PushWay.FCM)
            fanOut(sender { throw failure }, google) { devices ->
                devices.sendTwice(this)
            }

            assertEquals("$failure", 2, google.sent.size)
        }
        assertEquals(List(4) { "A push service refused a message, status unknown" }, logger.lines)
    }

    /** An error in the scope would end the deliveries of all webhooks, so the log is the only sign of it. */
    @Test
    fun `a database that fails does not end the relay`() {
        fanOut(FakePushSender()) { devices ->
            devices.close()
            send(alerts)
        }
        fanOut(FakePushSender(PushResult.Later(null))) { devices ->
            devices.saveAndSend(this)
            testScheduler.advanceTimeBy(delayTimeMillis = 5_000)
            devices.close()
        }

        assertEquals(2, logger.lines.size)
        logger.lines.forEach { assertTrue(it, it.startsWith("A push message is lost, because the relay failed with")) }
    }

    @Test
    fun `a sender that hangs does not stop the others`() {
        val google = FakePushSender(way = PushWay.FCM)
        val answer = CompletableDeferred<PushResult>()
        fanOut(sender { answer.await() }, google) { devices ->
            devices.sendTwice(this)

            assertEquals(2, google.sent.size)
            answer.complete(PushResult.Delivered)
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

    /** Each webhook would otherwise keep its own message for 10 minutes while a push service is down. */
    @Test
    fun `alerts that wait for a device become one message`() {
        val answer = CompletableDeferred<PushResult>()
        val sender = FakePushSender()
        val slow =
            object : PushSender by sender {
                override suspend fun send(
                    endpoint: PushEndpoint,
                    message: PushMessage,
                ) = sender.send(endpoint, message).also { answer.await() }
            }
        fanOut(slow) { devices ->
            devices.save(PHONE, SUBSCRIPTION, NOW)
            repeat(times = 500) { index ->
                send(listOf(firing("A${index % 3}", minutesAgo = 1)))
                testScheduler.advanceUntilIdle()
            }
            answer.complete(PushResult.Delivered)
        }

        val names = sender.sent.map { (_, message) -> message.firing.map(Fingerprint::value) }
        assertEquals(listOf(listOf("print-A0"), listOf("print-A1", "print-A0", "print-A2")), names)
    }

    @Test
    fun `a new alert does not wait for the end of a pause`() {
        val sender = FakePushSender(PushResult.Later(Duration.ofMinutes(30)), PushResult.Delivered)
        val milliseconds =
            fanOut(sender) { devices ->
                devices.saveAndSend(this)
                testScheduler.advanceTimeBy(delayTimeMillis = 5_000)
                send(listOf(firing("Load", minutesAgo = 0), firing("Disk", minutesAgo = 1).resolved(minutesAgo = 0)))
            }

        assertEquals(5_000L, milliseconds)
        val both =
            PushMessage(PHONE, firing = listOf(Fingerprint("print-Load")), resolved = listOf(Fingerprint("print-Disk")))
        assertEquals(listOf(messageFor(PHONE), both), sender.sent.map { it.second })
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

    private suspend fun DeviceStore.sendTwice(scene: Scene) {
        save(TABLET, SUBSCRIPTION, NOW)
        save(PHONE, fcm, NOW)
        repeat(times = 2) {
            scene.send(alerts)
            scene.testScheduler.advanceUntilIdle()
        }
    }

    private fun sender(answer: suspend () -> PushResult) =
        object : PushSender {
            override val way = PushWay.UNIFIED_PUSH

            override suspend fun send(
                endpoint: PushEndpoint,
                message: PushMessage,
            ) = answer()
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
