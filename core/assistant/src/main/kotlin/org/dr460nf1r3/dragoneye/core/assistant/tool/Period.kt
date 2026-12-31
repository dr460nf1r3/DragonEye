package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The start of a period if the model gives none. */
internal const val LAST_HOUR = "now-1h"
internal const val LAST_DAY = "now-24h"
internal const val NOW = "now"
internal const val TIME_MEANING =
    "A time such as `now-6h` or `2026-12-31T14:00:00+01:00`. Without an offset, it is in the time zone of the user."

internal fun Moments.periodOf(window: TimeWindow): TimeRange =
    rangeOf(window)
        ?: fail("`${window.from}` to `${window.to}` is no period. Write times such as `now-6h` or with a date.")
