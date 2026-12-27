package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.Duration
import java.time.Instant

private const val QUARTER = 15L
private const val HOURS_OF_SHIFT = 6L
private const val DAYS_OF_WEEK = 7L

/** A period that ends now. */
internal enum class ConsolePeriod(
    @get:StringRes val label: Int,
    val window: TimeWindow,
    private val length: Duration,
) {
    QUARTER_HOUR(R.string.console_quarter_hour, TimeWindow(from = "now-15m", to = "now"), Duration.ofMinutes(QUARTER)),
    HOUR(R.string.console_hour, TimeWindow(from = "now-1h", to = "now"), Duration.ofHours(1)),
    SHIFT(R.string.console_six_hours, TimeWindow(from = "now-6h", to = "now"), Duration.ofHours(HOURS_OF_SHIFT)),
    DAY(R.string.console_day, TimeWindow(from = "now-24h", to = "now"), Duration.ofDays(1)),
    WEEK(R.string.console_week, TimeWindow(from = "now-7d", to = "now"), Duration.ofDays(DAYS_OF_WEEK)),
    ;

    fun rangeAt(now: Instant): TimeRange = TimeRange(start = now - length, end = now)

    companion object {
        /** Null for the period of a link, which can be any period. */
        fun matching(window: TimeWindow): ConsolePeriod? = entries.find { it.window == window }
    }
}
