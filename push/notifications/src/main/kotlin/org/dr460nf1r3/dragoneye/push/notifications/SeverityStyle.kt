package org.dr460nf1r3.dragoneye.push.notifications

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf

/** How a notification shows a severity. The words are always there, because a colour alone does not say it. */
internal enum class SeverityStyle(
    val channel: AlertChannel,
    private val look: Severity,
    @get:StringRes val title: Int,
    @get:PluralsRes val count: Int,
) {
    CRITICAL(
        AlertChannel.CRITICAL,
        Severity.CRITICAL,
        R.string.notifications_critical,
        R.plurals.notifications_critical_count,
    ),
    WARNING(
        AlertChannel.WARNING,
        Severity.WARNING,
        R.string.notifications_warning,
        R.plurals.notifications_warning_count,
    ),
    INFO(AlertChannel.INFO, Severity.INFO, R.string.notifications_info, R.plurals.notifications_info_count),
    OTHER(AlertChannel.OTHER, Severity.NEUTRAL, R.string.notifications_other, R.plurals.notifications_other_count),
    ;

    /** The light scheme is enough, because Android changes the contrast of the colour for a dark background. */
    fun colorIn(context: Context): Int = dynamicLightColorScheme(context).colorOf(look).toArgb()
}

internal val AlertSeverity.style: SeverityStyle
    get() = SeverityStyle.valueOf(name)
