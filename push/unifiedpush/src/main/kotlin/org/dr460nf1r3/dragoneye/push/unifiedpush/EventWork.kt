package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.content.Context
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import kotlin.time.Duration.Companion.minutes

private const val WAKE_LOCK = "dragoneye:push"
private val MAX_WORK = 1.minutes

/**
 * Gives an event of the connector to the app after the callback of the service returned. The connector keeps the phone
 * awake only during the callback. The work belongs to the process, because the service can end before it.
 */
internal class EventWork(
    context: Context,
    private val events: PushEvents,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val orderedScope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))
    private val turn = Mutex()

    fun message(text: String) {
        launchAwake { events.onMessage(text) }
    }

    /** One after the other, so an old state does not replace a new one. A message does not wait for them. */
    fun registration(report: suspend PushEvents.() -> Unit) {
        launchAwake { turn.withLock { events.report() } }
    }

    private fun launchAwake(work: suspend () -> Unit) {
        val lock = stayAwake()
        orderedScope.launch { work() }.invokeOnCompletion { lock.release() }
    }

    private fun stayAwake(): WakeLock =
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK).apply {
            setReferenceCounted(false)
            acquire(MAX_WORK.inWholeMilliseconds)
        }
}
