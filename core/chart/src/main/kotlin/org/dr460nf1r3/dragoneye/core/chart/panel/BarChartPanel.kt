package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult.Unusable
import org.dr460nf1r3.dragoneye.core.chart.draw.VerticalBarLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.isHorizontal
import org.dr460nf1r3.dragoneye.core.chart.draw.neededSpace
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

// Nobody listens to more values of one category.
private const val SPOKEN_VALUES = 10

/** The bars in a dashboard, which do not react to a touch. */
@Composable
internal fun BarChartPanel(
    model: BarChartModel,
    content: BarChartContent,
    legend: StableList<LegendItem>,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = false, modifier = modifier) {
        val text = rememberPlotText()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
            if (remember(model, content, size, text) { model.isHorizontal(content, size, text) }) {
                HorizontalBars(model, content)
            } else {
                val fitting =
                    remember(model, content, size, text) {
                        val space = model.neededSpace(content, text, isHorizontal = false)
                        VerticalBarLayout(model, size, text).area.width / space
                    }
                val window = remember(model, fitting) { model.firstWindow(fitting) }
                PictureNeeds { DpSize(width = maxWidth * (model.names.count / fitting - 1), height = 0.dp) }
                Column {
                    VerticalBars(
                        model = model,
                        content = content,
                        window = window,
                        cursor = { null },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    MoreCategories(model, shown = model.places.indicesIn(window))
                }
            }
        }
        ItemLegend(legend, content.legend)
    }
}

/** The part of the axis with as many categories as are [fitting]. The last times are the ones that matter now. */
internal fun BarChartModel.firstWindow(fitting: Float): LongRange {
    val shown = fitting.toInt().coerceIn(minimumValue = 1, maximumValue = names.count)
    val length = shown * places.width
    val all = places.window
    return if (names.isTime) all.last - length..all.last else all.first..all.first + length
}

/** The number of the categories that are not [shown], and their worst state. */
@Composable
internal fun MoreCategories(
    model: BarChartModel,
    shown: IntRange,
    modifier: Modifier = Modifier,
) {
    MoreItems(
        count = model.names.more + model.names.count - shown.count(),
        modifier = modifier,
        worst = remember(model, shown) { model.states.worstOutside(shown) },
    )
}

/** The name of the [category] and its values, for a screen reader. */
@Composable
@ReadOnlyComposable
internal fun BarChartModel.sentence(category: Int): String {
    val spoken =
        series.take(SPOKEN_VALUES).mapNotNull { single ->
            readOut(single, category)?.let { single.field.name to it.withState(colorAt(single, category)) }
        }
    val values = if (series.size == 1) spoken.map { it.second } else spoken.map { (name, value) -> "$name $value" }
    val more = series.size - SPOKEN_VALUES
    val end = if (more > 0) pluralStringResource(R.plurals.chart_more, count = more, more) else null
    return stringResource(
        R.string.chart_series_value,
        names.texts[category],
        (values + listOfNotNull(end)).joinToString(", ").ifEmpty { stringResource(R.string.chart_no_data) },
    )
}

@Composable
@ReadOnlyComposable
internal fun Unusable.text(): String =
    stringResource(
        when (this) {
            Unusable.NO_DATA -> R.string.chart_no_data
            Unusable.NO_CATEGORIES -> R.string.chart_no_categories
            Unusable.NO_NUMBERS -> R.string.chart_no_numbers
        },
    )
