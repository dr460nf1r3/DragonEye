package org.dr460nf1r3.dragoneye.core.look

import androidx.annotation.DrawableRes

/** The part of a mark that its icon fills. A larger icon leaves the narrow part of the triangle and the diamond. */
public const val MARK_ICON_SHARE: Float = 0.5f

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

/** The outline of a mark, for an app without the library of the shapes. A test in `core:ui` compares both. */
@get:DrawableRes
public val Severity.shape: Int
    get() =
        when (this) {
            Severity.OK -> R.drawable.look_shape_ok
            Severity.INFO -> R.drawable.look_shape_info
            Severity.WARNING -> R.drawable.look_shape_warning
            Severity.CRITICAL -> R.drawable.look_shape_critical
            Severity.NEUTRAL -> R.drawable.look_shape_neutral
        }
