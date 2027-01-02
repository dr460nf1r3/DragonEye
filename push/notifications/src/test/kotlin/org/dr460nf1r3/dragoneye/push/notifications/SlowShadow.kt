package org.dr460nf1r3.dragoneye.push.notifications

import android.app.NotificationManager
import android.service.notification.StatusBarNotification
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNotificationManager

/** A phone that makes a change after the call for it, as Android does. The one of Robolectric is never late. */
@Implements(NotificationManager::class)
class SlowShadow : ShadowNotificationManager() {
    /** The notifications from before the changes, or null for the ones of this moment. */
    var answer: Array<StatusBarNotification>? = null

    @Implementation
    override fun getActiveNotifications(): Array<StatusBarNotification> = answer ?: super.getActiveNotifications()
}

internal inline fun Phone.slowly(changes: () -> Unit) {
    val shadow = shadowOf(manager) as SlowShadow
    shadow.answer = manager.activeNotifications
    changes()
    shadow.answer = null
}
