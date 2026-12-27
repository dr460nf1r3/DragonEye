package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import java.time.Duration

/**
 * Sends the alerts of a webhook to each device. It works in the [scope], so Alertmanager does not wait for the push
 * services. A service that wants a very long pause gets no other try, because the alert is old then. A restart of the
 * relay loses the messages that still wait for one.
 */
class AlertFanOut(
    private val devices: DeviceStore,
    senders: List<PushSender>,
    private val scope: CoroutineScope,
    private val logger: Logger,
) {
    private val senders = senders.associateBy(PushSender::way)

    fun send(alerts: List<WebhookMessage.Alert>) {
        val (resolved, firing) = alerts.partition { it.status == WebhookMessage.Status.RESOLVED }
        scope.launch {
            devices.all().forEach { device ->
                val message = PushMessage.naming(device.id, firing = firing.names(), resolved = resolved.names())
                launch { deliver(device, message) }
            }
        }
    }

    private suspend fun deliver(
        device: Device,
        message: PushMessage,
    ) {
        val pauses = PAUSES.iterator()
        do {
            val result =
                senders[device.endpoint.way]?.send(device.endpoint, message) ?: PushResult.Refused(status = null)
            val pause =
                if (result is PushResult.Later &&
                    pauses.hasNext()
                ) {
                    pauses.next().orLonger(result.after)
                } else {
                    null
                }
            if (pause == null) finish(device, result) else delay(pause.toMillis())
        } while (pause != null && device in devices)
    }

    private suspend fun finish(
        device: Device,
        result: PushResult,
    ) {
        when (result) {
            PushResult.Delivered -> {
                return
            }

            PushResult.Gone -> {
                devices.remove(device)
                logger.info("Removed a device, because its push service does not know it any more")
            }

            is PushResult.Later -> {
                logger.warn("A push service did not take a message, and the relay does not try again")
            }

            is PushResult.Refused -> {
                logger.warn("A push service refused a message, status ${result.status ?: "unknown"}")
            }
        }
    }

    private fun Duration.orLonger(other: Duration?): Duration? =
        coerceAtLeast(other ?: this).takeIf { it <= LONGEST_PAUSE }

    private fun List<WebhookMessage.Alert>.names() = map { Fingerprint(it.fingerprint) }

    private companion object {
        val PAUSES = listOf(10L, 20L, 40L, 80L, 160L, 320L).map(Duration::ofSeconds)
        val LONGEST_PAUSE: Duration = Duration.ofHours(1)
    }
}
