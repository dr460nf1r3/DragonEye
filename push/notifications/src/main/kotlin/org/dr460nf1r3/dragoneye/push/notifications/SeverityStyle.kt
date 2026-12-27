package org.dr460nf1r3.dragoneye.push.notifications

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.look

/** Where a notification with a severity goes, and how the lock screen counts it. */
internal enum class SeverityStyle(
    val channel: AlertChannel,
    @get:PluralsRes val count: Int,
) {
    CRITICAL(AlertChannel.CRITICAL, R.plurals.notifications_critical_count),
    WARNING(AlertChannel.WARNING, R.plurals.notifications_warning_count),
    INFO(AlertChannel.INFO, R.plurals.notifications_info_count),
    OTHER(AlertChannel.OTHER, R.plurals.notifications_other_count),
}

internal val AlertSeverity.style: SeverityStyle
    get() = SeverityStyle.valueOf(name)

/** The light scheme is enough, because Android changes the contrast of the colour for a dark background. */
internal fun AlertSeverity.colorIn(context: Context): Int = dynamicLightColorScheme(context).colorOf(look).toArgb()
