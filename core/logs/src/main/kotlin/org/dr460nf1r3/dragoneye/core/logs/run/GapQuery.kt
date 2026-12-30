package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Asks for the lines that a tail did not send. */
internal class GapQuery(
    private val source: LogSource,
    private val profile: Profile,
    private val query: LogQuery,
    private val clock: Clock,
    private val threads: CoroutineDispatcher,
) {
    /** The lines from [since] until now, or as many of the newest ones as a list can hold. */
    suspend fun linesSince(since: Instant): Outcome<LogPaging> {
        val start = (since - LATEST_LINE).coerceAtLeast(query.range.start)
        val end = clock.instant().coerceAtLeast(start) + CLOCK_DIFFERENCE
        var gap = LogPaging(query.copy(range = TimeRange(start, end), limit = LogQuery.LIMITS.last))
        while (true) {
            val next = gap.next ?: return Outcome.Success(gap)
            when (val page = source.lines(profile, next).first()) {
                is Outcome.Success -> gap = withContext(threads) { gap.with(page.value) }
                is Outcome.Failure -> return page
            }
        }
    }

    private companion object {
        // A line of a slow sender can come after a newer one of another sender.
        val LATEST_LINE: Duration = Duration.ofSeconds(10)

        // The clock of the phone can be behind the one of the server.
        val CLOCK_DIFFERENCE: Duration = Duration.ofMinutes(5)
    }
}
