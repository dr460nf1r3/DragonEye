package org.dr460nf1r3.dragoneye.push.notifications

import android.app.NotificationManager
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNotificationManager

/** A phone whose user permits Live Updates. The one of Robolectric always refuses them. */
@Implements(NotificationManager::class)
class LiveUpdateShadow : ShadowNotificationManager() {
    var isPermitted: Boolean = true

    @Implementation
    fun canPostPromotedNotifications(): Boolean = isPermitted
}
