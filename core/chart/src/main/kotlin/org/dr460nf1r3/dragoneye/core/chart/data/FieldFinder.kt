package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.needs
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Mapping

/**
 * Finds the fields of one entry of the options in the columns of one frame.
 * Ported from prepSeries in public/app/plugins/panel/xychart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class FieldFinder(
    private val frames: List<Frame>,
) {
    fun seriesOf(
        options: XyChartContent.Series,
        columns: List<PanelField>,
        mapping: Mapping,
    ): List<XySeries> {
        val numbers = columns.filter { it.field.column is Column.Numbers }
        val x = columns.find { it.isX(options.x) } ?: return emptyList()
        val color = numbers.found(options.color)
        val size = numbers.found(options.size)
        val mapped = if (mapping == Mapping.AUTO) listOfNotNull(x, color, size) else listOf(x)
        val values =
            numbers.without(mapped).filter { field ->
                !field.isHidden && options.y?.let { field.isFoundBy(it) } != false
            }
        val shown = if (mapping == Mapping.MANUAL) values.take(1) else values
        val rest = columns.without(shown + listOfNotNull(x, color, size))
        return shown.map { y ->
            XySeries(
                name = options.name ?: y.name,
                x = x,
                y = y,
                size = size,
                color = color,
                rest = rest,
                ownColor = y.ownColor(),
            )
        }
    }

    private fun List<PanelField>.found(matcher: Matcher?): PanelField? =
        matcher?.let { find { field -> field.isFoundBy(it) } }

    private fun List<PanelField>.without(others: List<PanelField>) = filter { field -> others.none { it === field } }

    // Without a matcher, a time is not found, because the axis then is the first field with numbers.
    private fun PanelField.isX(matcher: Matcher?): Boolean =
        when (field.column) {
            is Column.Numbers -> matcher == null || isFoundBy(matcher)
            is Column.Times -> matcher != null && isFoundBy(matcher)
            is Column.Booleans, is Column.Texts, is Column.Nested -> false
        }

    private fun PanelField.isFoundBy(matcher: Matcher): Boolean =
        !matcher.needs(display.refused.all) && matcher.matches(field, frame, frames)
}
