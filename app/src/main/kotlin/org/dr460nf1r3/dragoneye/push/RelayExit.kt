package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 5.seconds

/**
 * Removes the phone from the relay while the app still has the token for it. A relay that is down does not stop what
 * the user wants. The [scope] then still ends the registration at the push service.
 */
internal class RelayExit(
    private val registrar: PushRegistrar,
    private val scope: CoroutineScope,
) {
    /** The phone does not register again during the [work]. */
    suspend fun <T> pauseDuring(work: suspend () -> T): T = registrar.pauseDuring(work)

    suspend fun leave(profile: Profile) {
        val end = scope.launch { registrar.leave(profile) }
        withTimeoutOrNull(LIMIT) { end.join() }
    }
}
