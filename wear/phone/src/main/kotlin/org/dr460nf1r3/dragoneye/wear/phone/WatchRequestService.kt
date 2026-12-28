package org.dr460nf1r3.dragoneye.wear.phone

import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.asTask
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths

/**
 * Google Play services keeps the process alive until the answer, and the work goes on after it. The work is `async` and
 * not `launch`, because a defect in it would otherwise end the process of the app.
 */
internal class WatchRequestService : WearableListenerService() {
    /** The answer is empty for a node that is no watch of this phone. Null means that nobody answers this [path]. */
    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? {
        if (path != WatchPaths.REQUEST) return null
        val objects = wearObjects(this)
        val answer = CompletableDeferred<ByteArray>()
        val work =
            objects.scope().async {
                if (nodeId in objects.dataLayer().watches().orEmpty()) {
                    objects.requests().answer(request) { answer.complete(it) }
                }
            }
        work.invokeOnCompletion { answer.complete(ByteArray(0)) }
        return answer.asTask()
    }
}
