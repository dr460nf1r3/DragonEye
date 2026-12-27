package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.feature.notifications.R

@get:StringRes
internal val Delivery.label: Int
    get() =
        when (this) {
            Delivery.SOUND -> R.string.notifications_sound
            Delivery.SILENT -> R.string.notifications_silent
            Delivery.NONE -> R.string.notifications_none
        }
