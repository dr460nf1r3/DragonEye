package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/** Calls [onClockChange] when the user or the network changes the zone or the clock of the phone. */
internal class ClockReceiver(
    private val onClockChange: () -> Unit,
) : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        onClockChange()
    }

    companion object {
        /** Android sends the second one also for a change between 12 and 24 hours. */
        val CHANGES: IntentFilter =
            IntentFilter().apply {
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
            }
    }
}
