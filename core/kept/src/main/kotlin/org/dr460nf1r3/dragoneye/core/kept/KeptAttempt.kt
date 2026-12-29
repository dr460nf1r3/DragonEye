package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import java.time.Clock

/**
 * The one rule for the last value of a screen. The kept value comes first, so the screen does not wait for a server
 * that does not answer. A failure keeps the value, unless its user is not known or has no right to see it. The next
 * attempt then has no value either, until the server gives one.
 */
public class KeptAttempt<T>(
    private val clock: Clock,
    /** Gives null for data that the phone does not keep. */
    private val kept: suspend (Profile) -> Dated<T>? = { null },
    /** Gives what the next value does not have, because a part of it failed. */
    private val complete: (last: T, next: T) -> T = { _, next -> next },
    private val read: suspend (Profile) -> Outcome<T>,
) {
    private var memory: Memory<T>? = null

    /** Asks the server one time. The next [owner] of the [profile] gets nothing of the one before. */
    public fun readings(
        profile: Profile,
        owner: String?,
    ): Flow<FeedReading<T>> =
        flow {
            val place = profile to owner
            val before = memory?.takeIf { it.owner == place }
            emit(FeedReading(before?.value, before?.problem, isLoading = true))
            coroutineScope {
                val answer = async { read(profile) }
                val last = if (before?.isRefused == true) null else before?.value ?: keptFor(place, before?.problem)
                val isNew = last != null && before?.value == null
                if (isNew && !answer.isCompleted) emit(FeedReading(last, before?.problem, isLoading = true))
                emit(readingAfter(place, answer.await(), last))
            }
        }

    private suspend fun keptFor(
        owner: Pair<Profile, String?>,
        problem: StackError?,
    ): Dated<T>? = kept(owner.first)?.also { memory = Memory(owner, it, problem) }

    private fun readingAfter(
        owner: Pair<Profile, String?>,
        answer: Outcome<T>,
        last: Dated<T>?,
    ): FeedReading<T> =
        when (answer) {
            is Outcome.Success -> {
                val value = Dated(last?.run { complete(value, answer.value) } ?: answer.value, clock.instant())
                memory = Memory(owner, value)
                FeedReading(value)
            }

            is Outcome.Failure -> {
                val shown = last.takeUnless { answer.error.isRefusal }
                memory = Memory(owner, shown, answer.error)
                FeedReading(shown, answer.error)
            }
        }

    private data class Memory<T>(
        val owner: Pair<Profile, String?>,
        val value: Dated<T>?,
        /** It stays during the next attempt, or its message would flicker while a screen reads again and again. */
        val problem: StackError? = null,
    ) {
        val isRefused get() = problem?.isRefusal == true
    }
}
