package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.tasks.await
import org.dr460nf1r3.dragoneye.core.wear.WATCH_CAPABILITY
import javax.inject.Inject

/** A phone without Google Play services or without a watch fails each task and throws nothing. */
internal class GooglePhoneDataLayer
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : PhoneDataLayer {
        private val capabilities get() = Wearable.getCapabilityClient(context)
        private val items get() = Wearable.getDataClient(context)

        override val watchChanges: Flow<Unit> =
            callbackFlow {
                val listener = CapabilityClient.OnCapabilityChangedListener { trySend(Unit) }
                capabilities.addListener(listener, WATCH_CAPABILITY)
                send(Unit)
                awaitClose { capabilities.removeListener(listener, WATCH_CAPABILITY) }
            }.conflate()

        override suspend fun watches(): Set<String>? =
            capabilities
                .getCapability(WATCH_CAPABILITY, CapabilityClient.FILTER_ALL)
                .resultOrNull()
                ?.run { nodes.mapTo(mutableSetOf()) { it.id } }

        override suspend fun ownNode(): String? =
            Wearable
                .getNodeClient(context)
                .localNode
                .resultOrNull()
                ?.id

        override suspend fun items(
            node: String,
            prefix: String,
        ): Map<String, ByteArray> =
            items
                .getDataItems(addressOf(node, prefix), DataClient.FILTER_PREFIX)
                .resultOrNull()
                ?.use { found -> found.associate { it.uri.path.orEmpty() to (it.data ?: ByteArray(0)) } }
                .orEmpty()

        override suspend fun put(
            path: String,
            content: ByteArray,
        ): Boolean = items.putDataItem(urgentItem(path, content)).resultOrNull() != null

        override suspend fun delete(
            node: String,
            path: String,
        ) {
            items.deleteDataItems(addressOf(node, path)).resultOrNull()
        }
    }

/** An item that is not urgent can wait for 30 minutes. */
internal fun urgentItem(
    path: String,
    content: ByteArray,
): PutDataRequest = PutDataRequest.create(path).setData(content).setUrgent()

/** Without the node, an address means the items of all nodes. */
internal fun addressOf(
    node: String,
    path: String,
): Uri =
    Uri
        .Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .authority(node)
        .path(path)
        .build()

internal suspend fun <T> Task<T>.resultOrNull(): T? {
    Tasks.whenAllComplete(this).await()
    return if (isSuccessful) result else null
}
