package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.notifications.R

/** The mark of a severity and the word for it. */
internal data class SeverityLook(
    val mark: Severity,
    @get:StringRes val label: Int,
)

internal val AlertSeverity.look: SeverityLook
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> SeverityLook(Severity.CRITICAL, R.string.notifications_critical)
            AlertSeverity.WARNING -> SeverityLook(Severity.WARNING, R.string.notifications_warning)
            AlertSeverity.INFO -> SeverityLook(Severity.INFO, R.string.notifications_info)
            AlertSeverity.OTHER -> SeverityLook(Severity.NEUTRAL, R.string.notifications_other)
        }

@get:StringRes
internal val Delivery.label: Int
    get() =
        when (this) {
            Delivery.SOUND -> R.string.notifications_sound
            Delivery.SILENT -> R.string.notifications_silent
            Delivery.NONE -> R.string.notifications_none
        }
