package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart
import org.dr460nf1r3.dragoneye.core.chart.data.XyPoints
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import java.text.NumberFormat
import java.util.Locale

@Composable
@ReadOnlyComposable
internal fun XyPoints.sentence(locale: Locale): String =
    (
        listOf(pluralStringResource(R.plurals.chart_points, count = total, series.name, total.asText(locale))) +
            extents.map { it.sentence() }
    ).joinToString()

@Composable
internal fun PointLimit(
    chart: XyChart,
    locale: Locale,
) {
    chart.limitText(locale)?.let { PanelNotice(it, Severity.INFO) }
}

/** Null if the chart draws all points. */
@Composable
@ReadOnlyComposable
internal fun XyChart.limitText(locale: Locale): String? {
    val shown = ordered.size
    return if (shown == total) {
        null
    } else {
        stringResource(R.string.chart_point_limit, shown.asText(locale), total.asText(locale))
    }
}

private fun Int.asText(locale: Locale): String = NumberFormat.getIntegerInstance(locale).format(this)
