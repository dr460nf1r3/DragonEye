package org.dr460nf1r3.dragoneye.lock

import android.app.Activity
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowActivity

/** Keeps what the activity says about its picture in the recent apps, because Robolectric does not. */
@Implements(Activity::class)
class RecentsPicture : ShadowActivity() {
    /** Null until the activity says it. */
    var isShown: Boolean? = null
        private set

    @Implementation
    protected fun setRecentsScreenshotEnabled(isEnabled: Boolean) {
        isShown = isEnabled
    }
}
