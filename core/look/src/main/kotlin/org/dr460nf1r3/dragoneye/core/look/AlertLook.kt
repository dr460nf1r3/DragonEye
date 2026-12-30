package org.dr460nf1r3.dragoneye.core.look

import androidx.annotation.PluralsRes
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

/** The mark of an alert whose label has this [severity]. */
public fun alertLook(severity: String?): Severity = AlertSeverity.named(severity).look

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

/** The number of alerts and the word, for example "2 critical". The number is a text, because it can be "999+". */
@get:PluralsRes
public val AlertSeverity.counted: Int
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> R.plurals.look_counted_critical
            AlertSeverity.WARNING -> R.plurals.look_counted_warning
            AlertSeverity.INFO -> R.plurals.look_counted_info
            AlertSeverity.OTHER -> R.plurals.look_counted_other
        }

/** The word for an alert whose label has this [severity]. */
@StringRes
public fun alertTitle(severity: String?): Int = AlertSeverity.named(severity).title
