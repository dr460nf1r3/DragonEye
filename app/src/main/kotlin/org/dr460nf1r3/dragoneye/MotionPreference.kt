package org.dr460nf1r3.dragoneye

import android.content.ContentResolver
import android.provider.Settings
import javax.inject.Inject

class MotionPreference
    @Inject
    constructor(
        private val resolver: ContentResolver,
    ) {
        /** The system sets the scale to zero when the user removes animations. */
        fun isMotionRemoved(): Boolean =
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
