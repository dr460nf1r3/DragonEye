package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Nobody waits longer for Google Play services. */
internal val OUTLET_LIMIT: Duration = 2.seconds

/**
 * What the phone keeps for the watch. The Data Layer also has it while the watch is away. If Google Play services did
 * not remove content that must go, the start of each later change removes it.
 */
@Singleton
public class WatchItems
    @Inject
    constructor(
        private val outlet: WatchOutlet,
        private val stored: WatchDebts,
    ) : ProfileData {
        // Two parts of the app can change an item at the same time, and the last one must know what the first one did.
        private val mutex = Mutex()
        private val debts = MutableStateFlow(Debts())
        private var isLoaded = false
        internal val owed: StateFlow<Debts> = debts.asStateFlow()

        /** Null if Google Play services do not say it. */
        internal suspend fun hasWatch(): Boolean? = withTimeoutOrNull(OUTLET_LIMIT) { outlet.hasWatch() }

        /**
         * The only way to the items. Null if Google Play services do not work or need too long. A call of them that
         * never ends thus cannot stop the ones after it.
         */
        internal suspend fun <T : Any> change(work: suspend (WatchOutlet) -> T): T? =
            withTimeoutOrNull(OUTLET_LIMIT) { mutex.withLock { if (settle()) work(outlet) else null } }

        /** Always a success, because a profile must not wait for Google Play services. They get the debt later. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> {
            empty(profile, end.toProblem())
            return Outcome.Success(Unit)
        }

        internal suspend fun empty(
            profile: ProfileId,
            problem: ReadProblem?,
        ) {
            if (change { outlet.empty(profile, problem) } != true) owe(profile, problem)
        }

        internal suspend fun owe(
            profile: ProfileId,
            problem: ReadProblem?,
        ) = book { it.copy(removals = it.removals + (profile to problem)) }

        /** The watch did not get the last answer for the [profile]. */
        internal suspend fun oweUpdate(profile: ProfileId) = book { it.copy(updates = it.updates + profile) }

        /** The watch has the last answer for the [profiles], or must not get it any more. */
        internal suspend fun payUpdates(profiles: Set<ProfileId>) {
            if (debts.value.updates.any { it in profiles }) book { it.copy(updates = it.updates - profiles) }
        }

        private suspend fun settle(): Boolean {
            if (!isLoaded) {
                isLoaded =
                    ifFileWorks {
                        val old = stored.read()
                        debts.update { old + it }
                    }
            }
            return debts.value.removals.all { (profile, problem) ->
                outlet.empty(profile, problem).also { isEmpty ->
                    if (isEmpty) book { it.copy(removals = it.removals - profile) }
                }
            }
        }

        // Each new debt starts the correction again, which can end the caller before the file has the debt.
        private suspend fun book(change: (Debts) -> Debts) =
            withContext(NonCancellable) {
                ifFileWorks { stored.update(change) }
                debts.update(change)
            }

        // Without it, this process still knows its own debts, and the next change tries it again.
        private inline fun ifFileWorks(work: () -> Unit): Boolean =
            try {
                work()
                true
            } catch (_: IOException) {
                false
            }
    }

private fun ProfileEnd.toProblem(): ReadProblem? =
    when (this) {
        ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> ReadProblem.SIGNED_OUT
        ProfileEnd.DELETED, ProfileEnd.MOVED -> null
    }

private suspend fun WatchOutlet.empty(
    profile: ProfileId,
    problem: ReadProblem?,
): Boolean {
    val items = items()
    if (items != null && profile !in items) return true
    val empty = items?.get(profile)?.copy(reading = Reading(last = null, problem = problem))
    return if (empty == null) delete(profile) else write(empty) || delete(profile)
}
