package org.dr460nf1r3.dragoneye.feature.silences.action

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblems
import javax.inject.Inject

/**
 * Runs each write in the [scope] of the process, because the server can have the change when the user closes the
 * screen. A result that no screen waits for goes to the [problems], except a success, which the lists show.
 */
internal class SilenceWrites
    @Inject
    constructor(
        private val owners: ProfileOwners,
        private val problems: SilenceProblems,
        private val scope: SilenceScope,
    ) {
        /** Another user of the [profile] stops the [run], so no request has the login of that user. */
        suspend fun <T> finish(
            profile: Profile,
            write: SilenceProblem.Write,
            run: suspend () -> Outcome<T>,
        ): Outcome<T> {
            val work =
                scope.async {
                    val owner = owners.ownerOf(profile)
                    val outcome = runFor(owner, profile, run)
                    outcome to outcome.problem(profile, owner, write)
                }
            var isSeen = false
            try {
                return work.await().first.also { isSeen = true }
            } finally {
                if (!isSeen) tellLater(work)
            }
        }

        private fun tellLater(work: Deferred<Pair<*, SilenceProblem?>>) {
            scope.launch { work.await().second?.let(problems::add) }
        }

        // The end of the session is no other user. The next request then fails by itself, and the user learns why.
        private suspend fun <T> runFor(
            owner: String?,
            profile: Profile,
            run: suspend () -> T,
        ): T =
            coroutineScope {
                val requests = async { run() }
                val guard =
                    launch {
                        owners.owner(profile).first { it != null && it != owner }
                        requests.cancel()
                    }
                requests.await().also { guard.cancel() }
            }
    }

// Without an owner there is nobody to tell.
internal fun Outcome<*>.problem(
    profile: Profile,
    owner: String?,
    write: SilenceProblem.Write,
): SilenceProblem? {
    val reason = reason()
    return if (owner != null && reason != null) {
        SilenceProblem(profile = profile, owner = owner, write = write, reason = reason)
    } else {
        null
    }
}

private fun Outcome<*>.reason(): SilenceProblem.Reason? =
    when (this) {
        is Outcome.Failure -> {
            SilenceProblem.Reason.Failed(error)
        }

        is Outcome.Success -> {
            (value as? Submission.NeedsConfirmation)?.let {
                SilenceProblem.Reason.Unconfirmed(it.alerts)
            }
        }
    }
