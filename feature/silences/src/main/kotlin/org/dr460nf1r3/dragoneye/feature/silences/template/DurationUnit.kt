package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.feature.silences.R

/** The units of a duration that the user types. */
internal enum class DurationUnit(
    val minutes: Int,
    @param:StringRes val label: Int,
) {
    MINUTES(minutes = 1, label = R.string.silences_minutes),
    HOURS(minutes = 60, label = R.string.silences_hours),
    DAYS(minutes = 1440, label = R.string.silences_days),
}

/** The largest unit that needs no fraction. */
internal fun unitOf(minutes: Int): DurationUnit = DurationUnit.entries.last { minutes % it.minutes == 0 }

/** The minutes of a typed [number], or null if a template cannot have them. */
internal fun DurationUnit.minutesOf(number: String): Int? =
    number
        .trim()
        .toIntOrNull()
        ?.takeIf { it in 1..SilenceTemplate.MAX_MINUTES / minutes }
        ?.let { it * minutes }
