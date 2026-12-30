package org.dr460nf1r3.dragoneye.backup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async

/**
 * Ends the restore that an earlier process could not complete. What works with the profiles or the lock waits for it.
 * If the storage is full, the app still starts, and the next start tries it again.
 */
class StartRepair(
    scope: CoroutineScope,
    repair: suspend () -> Unit,
) {
    private val end = scope.async { repair() }

    suspend fun await() {
        end.await()
    }
}
