package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The operator can change the limits while a message waits for another attempt, which can take many minutes. */
@OptIn(ExperimentalCoroutinesApi::class)
class FanOutLimitsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val onlyCritical = listOf(LabelMatcher(name = "severity", value = "critical"))

    @Test
    fun `a waiting message names no alert that the operator does not permit any more`() {
        val names = namesAfter(UserLimits(groups = listOf("db"), matchers = onlyCritical))

        assertEquals(listOf(listOf("db-critical", "db-info"), listOf("db-critical")), names)
    }

    @Test
    fun `a waiting message without a permitted alert is not sent`() {
        val names = namesAfter(UserLimits(groups = listOf("web")))

        assertEquals(listOf(listOf("db-critical", "db-info")), names)
    }

    /** The app then reads all alerts, and applies the limits of the operator itself. */
    @Test
    fun `a waiting message for too many alerts stays without the names`() {
        val alerts = List(101) { teamAlert("db-$it") }

        val sent = sentAfter(UserLimits(groups = listOf("web")), alerts)

        assertEquals(listOf(100, 0), sent.map { it.firing.size })
        assertEquals(listOf(false, false), sent.map(PushMessage::isComplete))
    }

    private fun namesAfter(limits: UserLimits): List<List<String>> =
        sentAfter(limits, listOf("db-critical", "db-info", "web-critical").map(::teamAlert))
            .map { message -> message.firing.map(Fingerprint::shortName) }

    private fun sentAfter(
        limits: UserLimits,
        alerts: List<WebhookMessage.Alert>,
    ): List<PushMessage> {
        val sender = FakePushSender(PushResult.Later(null), PushResult.Delivered)
        fanOutIn(folder.root.toPath(), listOf(sender)) { devices ->
            devices.save(userOf(group = "db"), PHONE)
            send(alerts)
            testScheduler.advanceTimeBy(delayTimeMillis = 5_000)
            limit("anna", limits)
        }
        return sender.sent.map { (_, message) -> message }
    }
}

private val Fingerprint.shortName: String
    get() = value.removePrefix("print-")
