package org.dr460nf1r3.dragoneye.relay

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** Counts the requests of each user in periods of one minute, so one phone with an error does not stop the others. */
internal class RequestLimit(
    private val clock: Clock,
) {
    private val periods = ConcurrentHashMap<Long, Period>()

    /** Counts one request. Null if it is permitted, and otherwise the time until the next period. */
    fun waitOf(user: RelayUser): Duration? {
        if (user.login == RelayUser.Login.SHARED) return null
        val now = clock.instant()
        val period =
            periods.compute(user.id) { _, last -> last?.takeIf { now in it }?.next() ?: Period(now, count = 1) }
        return period?.takeIf { it.count > MAX_REQUESTS }?.let { Duration.between(now, it.end) }
    }

    private class Period(
        val start: Instant,
        val count: Int,
    ) {
        val end: Instant = start + LENGTH

        /** A clock that goes back also starts a new period. */
        operator fun contains(time: Instant): Boolean = time >= start && time < end

        fun next() = Period(start, count + 1)
    }

    private companion object {
        const val MAX_REQUESTS = 120
        val LENGTH: Duration = Duration.ofMinutes(1)
    }
}
