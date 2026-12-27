package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY

internal class FakeWatchDataLayer : WatchDataLayer {
    val stored = MutableStateFlow(emptyMap<String, List<ByteArray>>())
    var phones = mapOf(PHONE_CAPABILITY to "phone")
    val replies = mutableMapOf<String, Reply>()

    override fun items(path: String): Flow<List<ByteArray>> = stored.map { it[path].orEmpty() }

    override suspend fun phoneWith(capability: String): String? = phones[capability]

    override suspend fun request(
        phone: String,
        path: String,
    ): Reply = replies.getValue(path)
}
