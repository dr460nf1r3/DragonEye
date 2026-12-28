package org.dr460nf1r3.dragoneye.core.look

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity

/** The mark of a severity. */
public val AlertSeverity.look: Severity
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> Severity.CRITICAL
            AlertSeverity.WARNING -> Severity.WARNING
            AlertSeverity.INFO -> Severity.INFO
            AlertSeverity.OTHER -> Severity.NEUTRAL
        }

/** The word for a severity, because the mark alone does not say it. */
@get:StringRes
public val AlertSeverity.title: Int
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> R.string.look_critical
            AlertSeverity.WARNING -> R.string.look_warning
            AlertSeverity.INFO -> R.string.look_info
            AlertSeverity.OTHER -> R.string.look_other
        }
