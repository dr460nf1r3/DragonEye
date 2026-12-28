package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.ui.R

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
            AlertSeverity.CRITICAL -> R.string.ui_critical
            AlertSeverity.WARNING -> R.string.ui_warning
            AlertSeverity.INFO -> R.string.ui_info
            AlertSeverity.OTHER -> R.string.ui_other
        }

/** The word for an alert whose label has this [severity]. */
@StringRes
public fun alertTitle(severity: String?): Int = AlertSeverity.named(severity).title

/** The [name] of an alert, or words that say that it has none. */
@Composable
@ReadOnlyComposable
public fun shownAlertName(name: String?): String = name ?: stringResource(R.string.ui_unnamed_alert)
