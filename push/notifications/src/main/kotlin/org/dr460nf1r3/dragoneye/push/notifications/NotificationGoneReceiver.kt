package org.dr460nf1r3.dragoneye.push.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors

/**
 * Hears that a notification is gone without a call of the app. After its time Android removes only the notification,
 * and the app is often not running then. Only this app can send to it.
 */
internal class NotificationGoneReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val profile = ProfileGroup.profileOf(intent) ?: return
        EntryPointAccessors
            .fromApplication(context, NotificationActionEntryPoint::class.java)
            .posted()
            .updateSummary(profile)
    }
}
