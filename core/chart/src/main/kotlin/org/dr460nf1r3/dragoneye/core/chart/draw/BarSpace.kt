package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

private val THINNEST_BAR = 16.dp
private const val THINNEST_SHARE = 0.01

// The widest text is one of the longest ones, and to measure each of a thousand is slow.
private const val MEASURED_TEXTS = 5
private const val SAMPLED_CATEGORIES = 50

/**
 * The pixels that a category needs at least, so that each bar can be seen and touched. If the dashboard always wants
 * the values, a bar is also as wide as its value.
 */
internal fun BarChartModel.neededSpace(
    content: BarChartContent,
    text: PlotText,
    isHorizontal: Boolean,
    touchSize: Dp = 0.dp,
): Float {
    val label =
        when {
            content.valueVisibility != ValueVisibility.ALWAYS -> 0f
            isHorizontal -> text.lineHeight
            else -> text.widestOf(sampledTexts())
        }
    val bar = maxOf(a = text.pixels(THINNEST_BAR), b = label)
    val name = if (isHorizontal) text.lineHeight else 0f
    return maxOf(a = (bar / thinnest.coerceAtLeast(THINNEST_SHARE)).toFloat(), b = text.pixels(touchSize), c = name)
}

/**
 * Whether the bars go to the right. Grafana only compares the width with the height of the panel. Here the bars also go
 * to the right if the names of the categories do not fit below them, and times always go to the right themselves.
 */
internal fun BarChartModel.isHorizontal(
    content: BarChartContent,
    size: Size,
    text: PlotText,
): Boolean =
    when (content.orientation) {
        Orientation.HORIZONTAL -> {
            true
        }

        Orientation.VERTICAL -> {
            false
        }

        Orientation.AUTO -> {
            val name = if (names.isHidden) 0f else text.widestOf(names.longest) + text.pixels(LABEL_DISTANCE)
            val needed = maxOf(a = neededSpace(content, text, isHorizontal = false), b = name)
            !names.isTime && (size.width < size.height || needed * names.count > size.width * PLOT_SHARE)
        }
    }

// The labels of the values take the rest of the width.
private const val PLOT_SHARE = 0.85f

internal fun PlotText.widestOf(texts: List<String>): Float =
    texts.sortedByDescending { it.length }.take(MEASURED_TEXTS).maxOfOrNull(::widthOf) ?: 0f

private fun BarChartModel.sampledTexts(): List<String> =
    (0 until minOf(a = names.count, b = SAMPLED_CATEGORIES)).flatMap { category -> bars(category).map { it.text } }
