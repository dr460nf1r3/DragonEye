package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

internal class GooglePhoneDataLayer
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : PhoneDataLayer {
        /** A phone without Google Play services or without a watch fails the task and throws nothing. */
        override suspend fun put(
            path: String,
            content: ByteArray,
        ): Boolean {
            val task = Wearable.getDataClient(context).putDataItem(urgentItem(path, content))
            Tasks.whenAllComplete(task).await()
            return task.isSuccessful
        }
    }

/** An item that is not urgent can wait for 30 minutes. */
internal fun urgentItem(
    path: String,
    content: ByteArray,
): PutDataRequest = PutDataRequest.create(path).setData(content).setUrgent()
