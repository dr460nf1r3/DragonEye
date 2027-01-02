package org.dr460nf1r3.dragoneye.push.notifications

import android.app.PendingIntent
import android.os.Bundle

private const val TEXT = "text"
private const val COUNTS = "counts"
private const val ALERTS_LINK = "alerts"
private const val INVESTIGATION_LINK = "investigation"

/**
 * What an investigation changes in the notification of an alert group. The notification keeps it, so the app does not
 * have to read the alerts again for a verdict.
 */
internal class AlertCard(
    /** The lines about the alerts. Empty if they say nothing more than the title. */
    val text: String,
    /** The text of the lock screen. */
    val counts: String,
    val alertsLink: PendingIntent,
    val investigationLink: PendingIntent,
) {
    fun toBundle(): Bundle =
        Bundle().apply {
            putString(TEXT, text)
            putString(COUNTS, counts)
            putParcelable(ALERTS_LINK, alertsLink)
            putParcelable(INVESTIGATION_LINK, investigationLink)
        }

    companion object {
        fun fromBundle(bundle: Bundle): AlertCard {
            fun text(key: String) = checkNotNull(bundle.getString(key))

            fun link(key: String) = checkNotNull(bundle.getParcelable(key, PendingIntent::class.java))
            return AlertCard(
                text = text(TEXT),
                counts = text(COUNTS),
                alertsLink = link(ALERTS_LINK),
                investigationLink = link(INVESTIGATION_LINK),
            )
        }
    }
}
