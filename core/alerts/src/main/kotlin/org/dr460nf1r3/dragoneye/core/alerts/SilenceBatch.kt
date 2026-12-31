package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

internal suspend fun SilenceControl.saveAll(orders: List<SilenceOrder>): Map<SilenceOrder, Outcome<SilenceId>> =
    orders.writeEach(SilenceOrder::profile) { save(it.profile, it.draft) }

/** Takes back what a batch saved. */
public suspend fun SilenceControl.expireAll(placed: List<PlacedSilence>): Map<PlacedSilence, Outcome<Unit>> =
    placed.writeEach(PlacedSilence::profile) { expire(it.profile, it.id) }

// The servers get their writes at the same time, and each one gets them one after another.
private suspend fun <T, R> List<T>.writeEach(
    profileOf: (T) -> Profile,
    write: suspend (T) -> Outcome<R>,
): Map<T, Outcome<R>> =
    coroutineScope {
        groupBy(profileOf)
            .values
            .map { own -> async { own.writeInTurn(write) } }
            .awaitAll()
            .flatMap { it.entries }
            .associate { it.toPair() }
    }

// Only an answer of the service is about one silence. Each other error would make the user wait for it again.
private suspend fun <T, R> List<T>.writeInTurn(write: suspend (T) -> Outcome<R>): Map<T, Outcome<R>> {
    var problem: StackError? = null
    return associateWith { item ->
        val known = problem
        if (known == null) {
            val answer = write(item)
            if (answer is Outcome.Failure && !answer.error.isAnswer) problem = answer.error.ofNextWrite
            answer
        } else {
            Outcome.Failure(known)
        }
    }
}

private val StackError.isAnswer: Boolean get() = this is StackError.Server || this == StackError.NotFound

// The next write never left the phone.
private val StackError.ofNextWrite: StackError
    get() = if (this == StackError.AnswerLost) StackError.Unreachable else this
