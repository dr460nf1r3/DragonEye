package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.feature.silences.R

@get:StringRes
internal val SilencePeriod.label: Int
    get() =
        when (this) {
            SilencePeriod.ONE_HOUR -> R.string.silences_one_hour
            SilencePeriod.FOUR_HOURS -> R.string.silences_four_hours
            SilencePeriod.ONE_DAY -> R.string.silences_one_day
        }
