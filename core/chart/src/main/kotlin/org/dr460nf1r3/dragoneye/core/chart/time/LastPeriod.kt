package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.annotation.PluralsRes
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

private val LAST = Regex("""now-(\d{1,6})([smhdwMy])""")
private val UNITS =
    mapOf(
        "s" to R.plurals.chart_last_seconds,
        "m" to R.plurals.chart_last_minutes,
        "h" to R.plurals.chart_last_hours,
        "d" to R.plurals.chart_last_days,
        "w" to R.plurals.chart_last_weeks,
        "M" to R.plurals.chart_last_months,
        "y" to R.plurals.chart_last_years,
    )

/** The number and the unit of a period that ends now, for example of `now-6h`. */
internal data class LastPeriod(
    val amount: Int,
    @get:PluralsRes val unit: Int,
)

/** Null if the period does not end now or has a border on the calendar. */
internal fun TimeWindow.toLastPeriod(): LastPeriod? {
    val match = LAST.matchEntire(from)
    return if (match == null || to != "now") {
        null
    } else {
        val (amount, unit) = match.destructured
        LastPeriod(amount = amount.toInt(), unit = UNITS.getValue(unit))
    }
}
