package org.dr460nf1r3.dragoneye.wear.watch

import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.asTask
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 10.seconds

/** Google Play services starts it for each change, also while the app is closed. It has a thread of its own. */
internal class PhoneEventService : WearableListenerService() {
    private val events by lazy { EntryPointAccessors.fromApplication(this, Objects::class.java).events() }
    private val scope = eventScope()

    override fun onDataChanged(buffer: DataEventBuffer) = events.onData()

    /** Waits for the end, because Android can stop the process after the return. */
    override fun onCapabilityChanged(info: CapabilityInfo) {
        val work = scope.async { withTimeoutOrNull(LIMIT) { events.onCapability(info.name) } }
        Tasks.await(work.asTask())
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Objects {
        fun events(): PhoneEvents
    }
}

internal fun eventScope(dispatcher: CoroutineDispatcher = Dispatchers.IO) = CoroutineScope(dispatcher)
