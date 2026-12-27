package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.alerts.R

internal val AlertSeverity.look: Severity
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> Severity.CRITICAL
            AlertSeverity.WARNING -> Severity.WARNING
            AlertSeverity.INFO -> Severity.INFO
            AlertSeverity.OTHER -> Severity.NEUTRAL
        }

@get:StringRes
internal val AlertSeverity.title: Int
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> R.string.alerts_critical
            AlertSeverity.WARNING -> R.string.alerts_warning
            AlertSeverity.INFO -> R.string.alerts_info
            AlertSeverity.OTHER -> R.string.alerts_other
        }
