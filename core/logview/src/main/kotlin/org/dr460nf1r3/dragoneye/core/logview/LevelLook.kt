package org.dr460nf1r3.dragoneye.core.logview

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** Six levels share four colours, so a colour never stands without the [title]. */
internal val LogLevel.look: Severity
    get() =
        when (this) {
            LogLevel.CRITICAL, LogLevel.ERROR -> Severity.CRITICAL
            LogLevel.WARNING -> Severity.WARNING
            LogLevel.INFO -> Severity.INFO
            LogLevel.DEBUG, LogLevel.TRACE -> Severity.NEUTRAL
        }

@get:StringRes
internal val LogLevel.title: Int
    get() =
        when (this) {
            LogLevel.CRITICAL -> Common.string.ui_critical
            LogLevel.ERROR -> R.string.logview_error
            LogLevel.WARNING -> Common.string.ui_warning
            LogLevel.INFO -> Common.string.ui_info
            LogLevel.DEBUG -> R.string.logview_debug
            LogLevel.TRACE -> R.string.logview_trace
        }
