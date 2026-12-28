package org.dr460nf1r3.dragoneye.wear.tile

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.shown
import java.time.Instant

/** What the user can read in a second. The tile and the complication show the same. */
internal sealed interface Glance {
    /** Without any alert to show. The app says more about the reason. */
    data class Message(
        @get:StringRes val text: Int,
    ) : Glance

    data class Counts(
        /** Null if the phone has only one profile, or if the app lock hides the name. */
        val profile: String?,
        /** The active alerts, the worst severity first. */
        val active: Map<AlertSeverity, Int>,
        /** Null if none is active, or if the app lock hides them. */
        val worst: WatchAlert?,
        val readAt: Instant,
        /** Null if the counts are old already. */
        val currentUntil: Instant?,
    ) : Glance {
        val total: Int get() = active.values.sum()
    }
}

internal fun PhoneData.toGlance(now: Instant): Glance =
    when (this) {
        PhoneData.Missing -> Glance.Message(R.string.tile_missing)
        PhoneData.UpdatePhone -> Glance.Message(R.string.tile_update_phone)
        PhoneData.UpdateWatch -> Glance.Message(R.string.tile_update_watch)
        is PhoneData.Alerts -> toGlance(now)
    }

private val Reading<*>.whyEmpty: Int
    get() = if (problem == ReadProblem.SIGNED_OUT) R.string.tile_signed_out else R.string.tile_no_data

private fun PhoneData.Alerts.toGlance(now: Instant): Glance {
    val alerts = shown(choice = null)
    val last = alerts.reading.last ?: return Glance.Message(alerts.reading.whyEmpty)
    return Glance.Counts(
        profile = alerts.name.takeIf { profiles.size > 1 },
        active = last.value.counts,
        worst = last.value.details?.run { this.alerts.find { !it.isSilenced } },
        readAt = last.readAt,
        currentUntil = alerts.currentUntil?.takeIf { it > now },
    )
}
