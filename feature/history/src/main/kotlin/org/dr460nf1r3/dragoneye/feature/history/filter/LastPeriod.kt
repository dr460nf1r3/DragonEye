package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.Duration

private const val DAYS_OF_WEEK = 7L
private const val DAYS_OF_MONTH = 30L

/** A period that ends now. The relay keeps 30 days by default. */
internal enum class LastPeriod(
    @get:StringRes val label: Int,
    val length: Duration,
) {
    DAY(R.string.history_last_day, Duration.ofDays(1)),
    WEEK(R.string.history_last_week, Duration.ofDays(DAYS_OF_WEEK)),
    MONTH(R.string.history_last_month, Duration.ofDays(DAYS_OF_MONTH)),
}
