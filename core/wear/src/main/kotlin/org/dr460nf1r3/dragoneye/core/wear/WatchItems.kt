package org.dr460nf1r3.dragoneye.core.wear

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

/** What the phone keeps for the watch. The Data Layer also has it while the watch is away. */
@Singleton
public class WatchItems
    @Inject
    constructor(
        internal val outlet: WatchOutlet,
    ) : KeptContent {
        // Two parts of the app can change an item at the same time, and the last one must know what the first one did.
        private val mutex = Mutex()

        internal suspend fun <T> change(work: suspend (WatchOutlet) -> T): T = mutex.withLock { work(outlet) }

        override suspend fun forget(
            profile: ProfileId,
            problem: ReadProblem?,
        ) {
            withTimeoutOrNull(OUTLET_LIMIT) {
                change { outlet ->
                    val items = outlet.items()
                    val item = items[profile]
                    if (item != null) {
                        outlet.write(item.copy(reading = Reading(last = null, problem = problem)))
                    } else if (profile in items) {
                        outlet.delete(profile)
                    }
                }
            }
        }
    }
