package org.dr460nf1r3.dragoneye.core.look

import androidx.annotation.DrawableRes

/** The meaning of a state. The phone and the watch have the same icon and [SeverityPalette] for it. */
public enum class Severity { OK, INFO, WARNING, CRITICAL, NEUTRAL }

@get:DrawableRes
public val Severity.icon: Int
    get() =
        when (this) {
            Severity.OK -> R.drawable.look_ok
            Severity.INFO -> R.drawable.look_info
            Severity.WARNING -> R.drawable.look_warning
            Severity.CRITICAL -> R.drawable.look_critical
            Severity.NEUTRAL -> R.drawable.look_neutral
        }
