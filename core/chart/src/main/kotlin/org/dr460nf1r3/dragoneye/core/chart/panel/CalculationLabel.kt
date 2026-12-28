package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.FooterValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard

private val LABELS =
    mapOf(
        Standard.LAST to R.string.chart_last,
        Standard.LAST_NOT_NULL to R.string.chart_last_not_null,
        Standard.FIRST to R.string.chart_first,
        Standard.FIRST_NOT_NULL to R.string.chart_first_not_null,
        Standard.MIN to R.string.chart_min,
        Standard.MIN_ABOVE_ZERO to R.string.chart_min_above_zero,
        Standard.MAX to R.string.chart_max,
        Standard.MEAN to R.string.chart_mean,
        Standard.MEDIAN to R.string.chart_median,
        Standard.VARIANCE to R.string.chart_variance,
        Standard.STANDARD_DEVIATION to R.string.chart_standard_deviation,
        Standard.SUM to R.string.chart_sum,
        Standard.COUNT to R.string.chart_count,
        Standard.COUNT_ALL to R.string.chart_count_all,
        Standard.RANGE to R.string.chart_range,
        Standard.DIFFERENCE to R.string.chart_difference,
        Standard.DIFFERENCE_PERCENT to R.string.chart_difference_percent,
        Standard.DELTA to R.string.chart_delta,
        Standard.STEP to R.string.chart_step,
        Standard.CHANGE_COUNT to R.string.chart_change_count,
        Standard.DISTINCT_COUNT to R.string.chart_distinct_count,
        Standard.ALL_IS_ZERO to R.string.chart_all_is_zero,
        Standard.ALL_IS_NULL to R.string.chart_all_is_null,
        Standard.ALL_VALUES to R.string.chart_all_values,
        Standard.UNIQUE_VALUES to R.string.chart_unique_values,
    )

@Composable
@ReadOnlyComposable
internal fun Calculation.label(): String =
    when (this) {
        is Standard -> stringResource(LABELS.getValue(this))
        is Calculation.Percentile -> stringResource(R.string.chart_percentile, percent)
    }

@Composable
@ReadOnlyComposable
internal fun FooterValue.shownText(): String = listOfNotNull(label?.label(), text).joinToString("  ")
