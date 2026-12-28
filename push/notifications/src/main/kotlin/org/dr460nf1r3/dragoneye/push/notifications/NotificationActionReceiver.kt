package org.dr460nf1r3.dragoneye.push.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Gets the touch on an action. Only this app can send to it. */
internal class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val touch = ActionIntents.touchOf(intent) ?: return
        val runner =
            EntryPointAccessors
                .fromApplication(context, NotificationActionEntryPoint::class.java)
                .runner()
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate)
            .launch { runner.run(touch) }
            .invokeOnCompletion { pending.finish() }
    }
}
