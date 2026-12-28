package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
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
    ) : KeptContent {
        // Two parts of the app can change an item at the same time, and the last one must know what the first one did.
        private val mutex = Mutex()
        private val debts = MutableStateFlow(emptyMap<ProfileId, ReadProblem?>())

        /** The profiles whose content must still go, each with the problem that the watch then shows. */
        internal val owed: StateFlow<Map<ProfileId, ReadProblem?>> = debts.asStateFlow()

        internal suspend fun hasWatch(): Boolean = withTimeoutOrNull(OUTLET_LIMIT) { outlet.hasWatch() } == true

        /**
         * The only way to the items. Null if Google Play services do not work or need too long. A call of them that
         * never ends thus cannot stop the ones after it.
         */
        internal suspend fun <T : Any> change(work: suspend (WatchOutlet) -> T): T? =
            withTimeoutOrNull(OUTLET_LIMIT) { mutex.withLock { if (settle()) work(outlet) else null } }

        override suspend fun forget(
            profile: ProfileId,
            problem: ReadProblem?,
        ) {
            if (change { outlet.empty(profile, problem) } != true) owe(profile, problem)
        }

        internal fun owe(
            profile: ProfileId,
            problem: ReadProblem?,
        ) = debts.update { it + (profile to problem) }

        private suspend fun settle(): Boolean =
            debts.value.all { (profile, problem) ->
                outlet.empty(profile, problem).also { isEmpty -> if (isEmpty) debts.update { it - profile } }
            }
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
