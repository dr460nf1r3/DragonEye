package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.NumberPlaces
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps

// Half of the largest number, so a sum with a place does not overflow.
private const val WITHOUT_GAPS = Long.MAX_VALUE / 2

// Two places that are rounded in different directions must not look like a gap.
private const val ROUNDING = 2L

/** What a trend panel draws, or the reason why it draws nothing. */
internal sealed interface TrendData {
    /** The horizontal axis is the field [x], whose numbers have their place in [places]. */
    data class Chart(
        val x: PanelField,
        val places: NumberPlaces,
        val model: TimeSeriesModel,
        /** The first one is that of [x], and then each series follows. */
        val extents: List<FieldExtent>,
    ) : TrendData

    sealed interface Problem : TrendData {
        data object SeveralFrames : Problem

        data class UnknownField(
            val name: String,
        ) : Problem

        data object NoNumbers : Problem

        data object NotAscending : Problem
    }
}

/**
 * The series of the only frame over the numbers of the [xField], or of the first field with numbers.
 * Ported from prepSeries in public/app/plugins/panel/trend/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun trendOf(
    fields: List<PanelField>,
    xField: String?,
): TrendData {
    val first = fields.firstOrNull()?.frame
    val x = fields.find { if (xField == null) it.hasNumbers else xField == it.field.name || xField == it.name }
    return when {
        fields.any { it.frame !== first } -> TrendData.Problem.SeveralFrames
        x == null && xField != null -> TrendData.Problem.UnknownField(xField)
        x == null || !x.hasNumbers -> TrendData.Problem.NoNumbers
        !x.numbers().areAscending() -> TrendData.Problem.NotAscending
        else -> chartOf(x, fields - x)
    }
}

private val PanelField.hasNumbers: Boolean get() = field.column is Column.Numbers

private fun PanelField.numbers(): List<Double?> = (field.column as? Column.Numbers)?.values.orEmpty()

private fun chartOf(
    x: PanelField,
    others: List<PanelField>,
): TrendData.Chart {
    val places = x.options.tightAxis(x.numbers().filterNotNull())
    val column = Column.Times(x.numbers().map { it?.let(places::placeOf) })
    val frame = Frame(refId = x.frame.refId, name = null, fields = listOf(x.field.copy(column = column)))
    val placed =
        others.map { it.copy(frame = frame, display = it.display.withOptions(it.options.withDistancesOn(places))) }
    val model = timeSeriesModel(placed, places.window)
    return TrendData.Chart(
        x = x,
        places = places,
        model = model,
        extents =
            listOf(x.extentOf(x.numbers())) +
                model.series.map { series -> series.field.extentOf(series.samples.map { it.value }) },
    )
}

// The dashboard gives a distance in the unit of the axis. A logarithmic axis has no such distance.
private fun FieldOptions.withDistancesOn(places: NumberPlaces): FieldOptions {
    fun distanceOf(length: Long): Long? = if (places.base == null) places.placeOf(places.bounds.min + length) else null

    val style = graph ?: GraphStyle()
    val longest = style.longestStepMilliseconds?.takeIf { it > 0 }?.let(::distanceOf)
    val gaps = style.gaps
    return copy(
        graph =
            style.copy(
                longestStepMilliseconds = longest?.plus(ROUNDING) ?: WITHOUT_GAPS,
                gaps =
                    if (gaps is Gaps.ConnectedBelow) {
                        Gaps.ConnectedBelow(distanceOf(gaps.milliseconds) ?: WITHOUT_GAPS)
                    } else {
                        gaps
                    },
            ),
    )
}
