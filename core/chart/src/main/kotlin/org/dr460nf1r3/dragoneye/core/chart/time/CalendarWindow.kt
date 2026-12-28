package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

private const val DAY = "now/d"
private const val WEEK = "now/w"
private const val MONTH = "now/M"
private const val YEAR = "now/y"

private const val FISCAL_QUARTER = "now/fQ"
private const val FISCAL_YEAR = "now/fy"

/**
 * The periods of the calendar. The dashboard knows the month in which its fiscal year starts.
 *
 * Ported from packages/grafana-ui/src/components/DateTimePickers/options.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal enum class CalendarWindow(
    from: String,
    @get:StringRes val label: Int,
    to: String = from,
) {
    YESTERDAY("now-1d/d", R.string.chart_yesterday),
    DAY_BEFORE_YESTERDAY("now-2d/d", R.string.chart_day_before_yesterday),
    DAY_LAST_WEEK("now-7d/d", R.string.chart_day_last_week),
    PREVIOUS_WEEK("now-1w/w", R.string.chart_previous_week),
    PREVIOUS_MONTH("now-1M/M", R.string.chart_previous_month),
    PREVIOUS_YEAR("now-1y/y", R.string.chart_previous_year),
    TODAY(DAY, R.string.chart_today),
    TODAY_SO_FAR(DAY, R.string.chart_today_so_far, NOW),
    THIS_WEEK(WEEK, R.string.chart_this_week),
    THIS_WEEK_SO_FAR(WEEK, R.string.chart_this_week_so_far, NOW),
    THIS_MONTH(MONTH, R.string.chart_this_month),
    THIS_MONTH_SO_FAR(MONTH, R.string.chart_this_month_so_far, NOW),
    THIS_YEAR(YEAR, R.string.chart_this_year),
    THIS_YEAR_SO_FAR(YEAR, R.string.chart_this_year_so_far, NOW),
    PREVIOUS_FISCAL_QUARTER("now-1Q/fQ", R.string.chart_previous_fiscal_quarter),
    PREVIOUS_FISCAL_YEAR("now-1y/fy", R.string.chart_previous_fiscal_year),
    THIS_FISCAL_QUARTER(FISCAL_QUARTER, R.string.chart_this_fiscal_quarter),
    THIS_FISCAL_QUARTER_SO_FAR(FISCAL_QUARTER, R.string.chart_this_fiscal_quarter_so_far, NOW),
    THIS_FISCAL_YEAR(FISCAL_YEAR, R.string.chart_this_fiscal_year),
    THIS_FISCAL_YEAR_SO_FAR(FISCAL_YEAR, R.string.chart_this_fiscal_year_so_far, NOW),
    ;

    val isFiscal = "/f" in from
    val window = TimeWindow(from = from, to = to)
}
