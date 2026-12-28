package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import androidx.startup.Initializer
import kotlinx.coroutines.launch

/**
 * The manifest starts it with the process, so `app` has no code that only `full` needs. The object graph is not for the
 * main thread, because it would delay the first screen.
 */
internal class WatchInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        WearScope().launch { wearObjects(context).presence().follow() }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
