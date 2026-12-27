package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.alerts.limitedTo
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * Sends the alerts of a webhook to each device of a user who can use one of the [logins]. A device only gets the
 * alerts that its user wants and the operator permits, and no message if there are none. The operator can remove a
 * user at any time, so the last step before each attempt is to look for the device, after the wait for a connection.
 * It works in the [background], so Alertmanager does not wait for the push services. Each device has its own [Outbox],
 * and a failure of one never reaches another. A new alert does not wait for the end of a pause. A service that wants a
 * very long pause gets no other try, because the alert is old then. A restart of the relay loses what it did not send
 * yet.
 */
class AlertFanOut(
    private val devices: DeviceStore,
    senders: List<PushSender>,
    private val background: CoroutineScope,
    private val logger: Logger,
    private val scopes: UserScopes,
    private val logins: Set<RelayUser.Login>,
) {
    private val senders = senders.associateBy(PushSender::way)
    private val outboxes = ConcurrentHashMap<Device, Outbox>()
    private val connections = Semaphore(MAX_CONNECTIONS)

    fun send(alerts: List<WebhookMessage.Alert>) {
        val (resolved, firing) = alerts.partition { it.status == WebhookMessage.Status.RESOLVED }
        background.launch {
            val receivers = isolated { devices.receivers(logins) }.onFailure(::report).getOrDefault(emptyList())
            outboxes.keys.retainAll(receivers.map(Receiver::device).toSet())
            receivers.forEach { receiver ->
                val alertsOfUser = scopes.scopeOf(receiver.user).limitedTo(receiver.matchers)
                val names = listOf(firing, resolved).map { it.namesIn(alertsOfUser) }
                if (names.any(List<Fingerprint>::isNotEmpty)) {
                    val message = PushMessage.naming(receiver.device.id, firing = names[0], resolved = names[1])
                    launch { isolated { add(receiver.device, message) }.onFailure(::report) }
                }
            }
        }
    }

    private suspend fun add(
        device: Device,
        message: PushMessage,
    ) {
        val outbox = outboxes.computeIfAbsent(device) { Outbox() }
        outbox.add(message) { deliver(device, it, outbox) }
    }

    private suspend fun deliver(
        device: Device,
        first: PushMessage,
        outbox: Outbox,
    ) {
        var message = first
        var pauses = PAUSES.iterator()
        do {
            val result = attemptIfKnown(device, message) ?: return
            val pause =
                if (result is PushResult.Later && pauses.hasNext()) pauses.next().orLonger(result.after) else null
            if (pause == null) {
                finish(device, result)
            } else {
                outbox.takeWithin(pause)?.let { newer ->
                    message = message.with(newer)
                    pauses = PAUSES.iterator()
                }
            }
        } while (pause != null)
    }

    private suspend fun attemptIfKnown(
        device: Device,
        message: PushMessage,
    ): PushResult? =
        connections.withPermit {
            if (device in devices) {
                val result = isolated { senders[device.endpoint.way]?.send(device.endpoint, message) }
                result.getOrNull() ?: PushResult.Refused(status = null)
            } else {
                null
            }
        }

    private fun report(failure: Throwable) {
        logger.warn("A push message is lost, because the relay failed with ${failure.name}")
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

    private fun List<WebhookMessage.Alert>.namesIn(scope: AlertScope) =
        filter { scope.accepts(it.labels) }.map { Fingerprint(it.fingerprint) }

    private companion object {
        val PAUSES = listOf(10L, 20L, 40L, 80L, 160L, 320L).map(Duration::ofSeconds)
        val LONGEST_PAUSE: Duration = Duration.ofHours(1)

        /** Each one needs memory for TLS. A push server that stalls holds its connection for [HTTP_LIMIT]. */
        const val MAX_CONNECTIONS = 50
    }
}
