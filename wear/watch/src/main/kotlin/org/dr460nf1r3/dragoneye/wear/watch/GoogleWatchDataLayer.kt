package org.dr460nf1r3.dragoneye.wear.watch

import android.content.Context
import android.net.Uri
import com.google.android.gms.common.api.ApiException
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Without Google Play services each task fails, and nothing throws. */
internal class GoogleWatchDataLayer
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : WatchDataLayer {
        private val data by lazy { Wearable.getDataClient(context) }

        /** Reads all items after each event, so an old read cannot replace the content of a newer event. */
        override fun items(path: String): Flow<List<ByteArray>> {
            val uri = uriOf(path)
            return callbackFlow {
                val listener = DataClient.OnDataChangedListener { trySend(Unit) }
                data.addListener(listener, uri, DataClient.FILTER_LITERAL).ended()
                send(Unit)
                awaitClose { data.removeListener(listener) }
            }.conflate().map { read(uri) }
        }

        override suspend fun phoneWith(capability: String): String? {
            val capabilities = Wearable.getCapabilityClient(context)
            val task = capabilities.getCapability(capability, CapabilityClient.FILTER_REACHABLE).ended()
            val phones = if (task.isSuccessful) task.result.nodes else emptySet()
            return phones.maxByOrNull { it.isNearby }?.id
        }

        override suspend fun request(
            phone: String,
            path: String,
        ): Reply {
            val task = Wearable.getMessageClient(context).sendRequest(phone, path, ByteArray(0)).ended()
            return if (task.isSuccessful) Reply.Content(task.result) else Reply.Failed(task.code())
        }

        private suspend fun read(uri: Uri): List<ByteArray> {
            val task = data.getDataItems(uri, DataClient.FILTER_LITERAL).ended()
            return if (task.isSuccessful) task.result.use { items -> items.mapNotNull { it.data } } else emptyList()
        }
    }

/** Each phone has its own item at the path. */
internal fun uriOf(path: String): Uri =
    Uri
        .Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .authority("*")
        .path(path)
        .build()

internal suspend fun <T> Task<T>.ended(): Task<T> {
    Tasks.whenAllComplete(this).await()
    return this
}

internal fun Task<*>.code(): Int? = (exception as? ApiException)?.statusCode
