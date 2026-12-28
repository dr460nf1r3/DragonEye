package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import java.time.Duration

/**
 * What waits for one device. One delivery runs at a time, and the alerts that come in the meantime become one message.
 * Many webhooks while a push service is down thus need no more memory than one.
 */
internal class Outbox {
    private val waiting = MutableStateFlow<WaitingMessage?>(null)
    private val turn = Mutex()

    /** Gives what waits to [deliver]. It returns at once if another call does this already. */
    suspend fun add(
        message: WaitingMessage,
        deliver: suspend (WaitingMessage) -> Unit,
    ) {
        waiting.update { it?.with(message) ?: message }
        while (waiting.value != null && turn.tryLock()) {
            try {
                take()?.let { deliver(it) }
            } finally {
                turn.unlock()
            }
        }
    }

    /** Only for the delivery that runs. Null if no other message comes before the end of the [pause]. */
    suspend fun takeWithin(pause: Duration): WaitingMessage? {
        withTimeoutOrNull(pause.toMillis()) { waiting.first { it != null } }
        return take()
    }

    private fun take(): WaitingMessage? = waiting.getAndUpdate { null }
}

/** One message in place of both. An alert that is in both has the state of the [newer] one. */
internal fun PushMessage.with(newer: PushMessage): PushMessage {
    val known = (newer.firing + newer.resolved).toSet()
    val both =
        PushMessage.naming(
            device = device,
            firing = newer.firing + (firing - known),
            resolved = newer.resolved + (resolved - known),
        )
    return both.copy(isComplete = both.isComplete && isComplete && newer.isComplete)
}
