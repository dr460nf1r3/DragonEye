package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.draw.NumberPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import java.util.Collections
import java.util.IdentityHashMap

private const val SECOND = 1000L
private const val MINUTE = 60 * SECOND

/** The horizontal axis of an XY chart, whose numbers can also be times. */
internal class XyAxis(
    val window: LongRange,
    val reach: ViewReach,
    val labels: PlaceLabels,
    val title: String?,
    private val placeOfNumber: (Double) -> Long?,
) {
    /** Null for a number that the axis cannot show, for example zero on a logarithmic one. */
    fun placeOf(number: Double): Long? = if (number.isFinite()) placeOfNumber(number) else null
}

/**
 * The axis for the values of all series, with the options of the first one.
 * Ported from prepConfig in public/app/plugins/panel/xychart/scatter.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun xyAxisOf(
    series: List<XySeries>,
    region: Region,
): XyAxis {
    val first = series.first().x
    val options = first.options
    val numbers = series.map { it.x }.withoutRepeats().flatMap(PanelField::finiteNumbers)
    val isHidden = options.axis.placement == Placement.HIDDEN
    val title = (options.axis.label ?: commonTitle(series.map { it.x.name })).takeUnless { isHidden }
    val hidden = PlaceLabels { _, _, _ -> emptyList() }.takeIf { isHidden }
    return if (first.field.column is Column.Times) {
        val window = timesOf(numbers)
        XyAxis(
            window = window,
            reach = ViewReach(lengths = SECOND..maxOf(a = SECOND, b = window.last - window.first), bounds = window),
            labels = hidden ?: TimePlaceLabels(region),
            title = title,
            placeOfNumber = Double::toLong,
        )
    } else {
        val places = options.paddedAxis(numbers)
        XyAxis(
            window = places.window,
            reach = places.reach,
            labels = hidden ?: NumberPlaceLabels(places, first.display),
            title = title,
            placeOfNumber = places::placeOf,
        )
    }
}

/** Many series can have the same field. A comparison of its values would take too long. */
internal fun List<PanelField>.withoutRepeats(): List<PanelField> {
    val known = Collections.newSetFromMap(IdentityHashMap<PanelField, Boolean>())
    return filter(known::add)
}

private fun PanelField.finiteNumbers(): List<Double> =
    (0 until field.column.size).mapNotNull { row -> numberAt(row)?.takeIf(Double::isFinite) }

private fun timesOf(numbers: List<Double>): LongRange {
    val first = numbers.minOrNull()?.toLong() ?: 0
    val last = numbers.maxOrNull()?.toLong() ?: 0
    return if (last - first < SECOND) first - MINUTE..last + MINUTE else first..last
}
