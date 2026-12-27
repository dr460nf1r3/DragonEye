package org.dr460nf1r3.dragoneye.wear.phone

import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.asTask
import org.dr460nf1r3.dragoneye.core.wear.SyncProof

/** Google Play services keeps the process alive until the answer. */
internal class WatchRequestService : WearableListenerService() {
    /** The answer is empty if the phone could not write. Null means that nobody answers this [path]. */
    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? {
        if (path != SyncProof.REQUEST_PATH) return null
        val objects = wearObjects(this)
        val answer = objects.scope().async { objects.writer().write()?.toBytes() ?: ByteArray(0) }
        return answer.asTask()
    }
}
