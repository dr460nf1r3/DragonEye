package org.dr460nf1r3.dragoneye.core.logs.run

import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOutage
import java.time.Clock
import java.time.Duration
import java.time.Instant

private const val FIRST_SERVER_ERROR = 500

/** Decides when a tail that ended connects again. */
internal class Attempts(
    private val clock: Clock,
) {
    private var failures = 0
    private var openedAt: Instant? = null
    private var failingSince: Instant? = null

    fun opened() {
        openedAt = clock.instant()
        failingSince = null
    }

    /** The longest time to wait before the next attempt. Null if there is none. */
    fun waitAfter(end: TailEnd): Duration? {
        val isStable = endConnection()
        return when (end) {
            TailEnd.TimeIsUp -> if (isStable) Duration.ZERO else nextPause()
            is TailEnd.Failed -> waitAfter(end.error)
            TailEnd.TooManyTails, TailEnd.NoWebSocket -> null
        }
    }

    // A server that opens each connection and closes it soon must not get an attempt each moment.
    private fun endConnection(): Boolean {
        val isStable = openedAt?.let { it + STABLE <= clock.instant() } == true
        openedAt = null
        if (isStable) failures = 0
        return isStable
    }

    private fun waitAfter(error: StackError): Duration? {
        val now = clock.instant()
        val since = failingSince ?: now
        failingSince = since
        val left = Duration.between(now, since + GIVE_UP)
        return when {
            !error.isTemporary() || left <= Duration.ZERO -> null
            error is StackError.NoNetwork -> left
            else -> nextPause()
        }
    }

    private fun nextPause(): Duration = PAUSES[failures.coerceAtMost(PAUSES.lastIndex)].also { failures++ }

    private fun StackError.isTemporary(): Boolean =
        isOutage || this == StackError.StorageFailed || serverStatus() >= FIRST_SERVER_ERROR

    private fun StackError.serverStatus(): Int = (this as? StackError.Server)?.status ?: 0

    private companion object {
        val STABLE: Duration = Duration.ofSeconds(30)
        val GIVE_UP: Duration = Duration.ofMinutes(10)
        val PAUSES: List<Duration> = listOf<Long>(1, 2, 4, 8, 16, 30).map(Duration::ofSeconds)
    }
}
