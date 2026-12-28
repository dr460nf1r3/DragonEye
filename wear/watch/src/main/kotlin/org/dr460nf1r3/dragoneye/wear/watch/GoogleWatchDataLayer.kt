package org.dr460nf1r3.dragoneye.wear.watch

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.CapabilityInfo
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
        override fun items(start: String): Flow<List<ByteArray>> {
            val uri = uriOf(start)
            return callbackFlow {
                val listener = DataClient.OnDataChangedListener { trySend(Unit) }
                data.addListener(listener, uri, DataClient.FILTER_PREFIX).ended()
                send(Unit)
                awaitClose { data.removeListener(listener) }
            }.conflate().map { read(uri) }
        }

        override suspend fun delete(start: String) {
            data.deleteDataItems(uriOf(start), DataClient.FILTER_PREFIX).ended()
        }

        override suspend fun phoneWith(capability: String): String? {
            val task = find(capability, CapabilityClient.FILTER_REACHABLE)
            val phones = if (task.isSuccessful) task.result.nodes else emptySet()
            return phones.maxByOrNull { it.isNearby }?.id
        }

        override suspend fun isGone(capability: String): Boolean {
            val task = find(capability, CapabilityClient.FILTER_ALL)
            return task.isSuccessful && task.result.nodes.isEmpty()
        }

        override suspend fun request(
            phone: String,
            path: String,
            content: ByteArray,
        ): ByteArray? {
            val task = Wearable.getMessageClient(context).sendRequest(phone, path, content).ended()
            return if (task.isSuccessful) task.result else null
        }

        override suspend fun open(
            phone: String,
            uri: String,
        ): Boolean = RemoteActivityHelper(context).startRemoteActivity(intentFor(uri), phone).isSuccessful()

        private suspend fun find(
            capability: String,
            filter: Int,
        ): Task<CapabilityInfo> = Wearable.getCapabilityClient(context).getCapability(capability, filter).ended()

        private suspend fun read(uri: Uri): List<ByteArray> {
            val task = data.getDataItems(uri, DataClient.FILTER_PREFIX).ended()
            return if (task.isSuccessful) task.result.use { items -> items.mapNotNull { it.data } } else emptyList()
        }
    }

/** Each phone has its own items at the path. */
internal fun uriOf(path: String): Uri =
    Uri
        .Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .authority("*")
        .path(path)
        .build()

/** Wear OS removes everything else from an intent. */
internal fun intentFor(uri: String): Intent =
    Intent(Intent.ACTION_VIEW, uri.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

internal suspend fun <T> Task<T>.ended(): Task<T> {
    Tasks.whenAllComplete(this).await()
    return this
}
