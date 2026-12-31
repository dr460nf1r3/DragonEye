package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.feature.silences.R

/** As a [SilenceTemplate] and a form keep it, because they can have other durations too. */
internal val SilencePeriod.minutes: Int get() = duration.toMinutes().toInt()

@get:StringRes
internal val SilencePeriod.label: Int
    get() =
        when (this) {
            SilencePeriod.ONE_HOUR -> R.string.silences_one_hour
            SilencePeriod.FOUR_HOURS -> R.string.silences_four_hours
            SilencePeriod.ONE_DAY -> R.string.silences_one_day
        }
