package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths

/** Only a request at the path of the phone gets an answer, and only the phone with the right capability gets it. */
internal class FakeWatchDataLayer : WatchDataLayer {
    val stored = MutableStateFlow(emptyMap<String, ByteArray>())
    var isConnected = true
    var isInstalled = true
    var isOpening = true

    /** The phone needs time until a test completes it. */
    val answer = CompletableDeferred<ByteArray?>()
    val requests = mutableListOf<ByteArray>()
    val opened = mutableListOf<String>()

    /** How often a read fails before the next one works. */
    var failures = 0

    override fun changes(start: String): Flow<Unit> = stored.map { }

    override suspend fun items(start: String): List<ByteArray>? {
        if (failures > 0) {
            failures--
            return null
        }
        return stored.value
            .filterKeys { it.startsWith(start) }
            .values
            .toList()
    }

    override suspend fun delete(start: String) {
        stored.update { items -> items.filterKeys { !it.startsWith(start) } }
    }

    override suspend fun phoneWith(capability: String): String? =
        "phone".takeIf { isConnected && isInstalled && capability == PHONE_CAPABILITY }

    override suspend fun isGone(capability: String): Boolean = capability == PHONE_CAPABILITY && !isInstalled

    override suspend fun request(
        phone: String,
        path: String,
        content: ByteArray,
    ): ByteArray? {
        if (path != WatchPaths.REQUEST) return null
        requests += content
        return answer.await()
    }

    override suspend fun open(
        phone: String,
        uri: String,
    ): Boolean {
        if (isOpening) opened += uri
        return isOpening
    }
}
