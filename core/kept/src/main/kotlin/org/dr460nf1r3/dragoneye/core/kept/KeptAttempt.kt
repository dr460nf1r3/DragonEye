package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import java.time.Clock

/**
 * The one rule for the last value of a screen. The kept value comes first, so the screen does not wait for a server
 * that does not answer. A failure keeps the value, unless its user is not known or has no right to see it.
 */
public class KeptAttempt<T>(
    private val clock: Clock,
    /** Gives null for data that the phone does not keep. */
    private val kept: suspend (Profile) -> Dated<T>? = { null },
    private val read: suspend (Profile) -> Outcome<T>,
) {
    private var memory: Pair<Profile, Dated<T>>? = null

    /** Asks the server one time. */
    public fun readings(profile: Profile): Flow<FeedReading<T>> =
        flow {
            val before = memory?.takeIf { (owner, _) -> owner == profile }?.second
            emit(FeedReading(before, isLoading = true))
            coroutineScope {
                val answer = async { read(profile) }
                val last = before ?: kept(profile)?.also { memory = profile to it }
                if (before == null && last != null && !answer.isCompleted) emit(FeedReading(last, isLoading = true))
                emit(readingAfter(profile, answer.await(), last))
            }
        }

    private fun readingAfter(
        profile: Profile,
        answer: Outcome<T>,
        last: Dated<T>?,
    ): FeedReading<T> =
        when (answer) {
            is Outcome.Success -> {
                val value = Dated(answer.value, clock.instant())
                memory = profile to value
                FeedReading(value)
            }

            is Outcome.Failure -> {
                val isHidden = answer.error.isRefusal
                if (isHidden) memory = null
                FeedReading(last.takeUnless { isHidden }, problem = answer.error)
            }
        }
}
