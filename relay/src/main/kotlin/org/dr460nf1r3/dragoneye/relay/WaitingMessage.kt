package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushMessage

/**
 * A message that is not sent yet. It keeps the labels of the alerts that it names, because the operator can change the
 * limits of the user while it waits.
 */
internal class WaitingMessage private constructor(
    private val message: PushMessage,
    private val labels: Map<Fingerprint, Map<String, String>>,
) {
    /** One message in place of both, with no more names than one. */
    fun with(newer: WaitingMessage): WaitingMessage {
        val both = message.with(newer.message)
        return WaitingMessage(both, (labels + newer.labels).filterKeys((both.firing + both.resolved).toSet()::contains))
    }

    /**
     * Only names what is in the [scope]. Null if nothing is left. A message that is not complete stays without names,
     * because it also stands for alerts that nobody can check here.
     */
    fun limitedTo(scope: AlertScope): PushMessage? {
        val permitted = labels.filterValues(scope::accepts).keys
        val firing = message.firing.filter(permitted::contains)
        val resolved = message.resolved.filter(permitted::contains)
        val hasNothing = message.isComplete && firing.isEmpty() && resolved.isEmpty()
        return if (hasNothing) null else message.copy(firing = firing, resolved = resolved)
    }

    companion object {
        fun naming(
            device: DeviceId,
            firing: List<WebhookMessage.Alert>,
            resolved: List<WebhookMessage.Alert>,
        ): WaitingMessage {
            val labels = (firing + resolved).associate { Fingerprint(it.fingerprint) to it.labels }
            val message = PushMessage.naming(device, firing = firing.names(), resolved = resolved.names())
            return WaitingMessage(message, labels.filterKeys((message.firing + message.resolved).toSet()::contains))
        }

        private fun List<WebhookMessage.Alert>.names() = map { Fingerprint(it.fingerprint) }
    }
}
