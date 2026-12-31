package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.draw.BarFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.HorizontalBarLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBars
import org.dr460nf1r3.dragoneye.core.chart.draw.drawUpright
import org.dr460nf1r3.dragoneye.core.chart.draw.neededSpace
import org.dr460nf1r3.dragoneye.core.chart.draw.painted
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds

internal val TOUCH_SIZE = 48.dp

// A few bars would otherwise fill a whole screen.
private val HIGHEST_ROW = 72.dp

/**
 * One row for each category, with bars that go to the right. With a [selection] the rows scroll and react to a touch.
 * Without it the chart has the rows that fit, and the number of the others.
 */
@Composable
internal fun HorizontalBars(
    model: BarChartModel,
    content: BarChartContent,
    modifier: Modifier = Modifier,
    selection: BarSelection? = null,
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val layout = remember(model, width, text) { HorizontalBarLayout(model, width, text) }
        val least =
            remember(model, content, text, selection == null) {
                val touchSize = if (selection == null) 0.dp else TOUCH_SIZE
                with(density) {
                    model.neededSpace(content = content, text = text, isHorizontal = true, touchSize = touchSize).toDp()
                }
            }
        val axisHeight = with(density) { layout.axisHeight.toDp() }
        val line = with(density) { text.lineHeight.toDp() }
        val available = maxHeight - axisHeight - layout.markHeight
        PictureNeeds { DpSize(width = 0.dp, height = least * model.names.count - available) }
        val isComplete = model.names.more == 0 && least * model.names.count <= available
        val fitting = if (isComplete) model.names.count else ((available - line) / least).toInt()
        val shown =
            if (selection != null) {
                model.names.count
            } else {
                fitting.coerceIn(minimumValue = 1, maximumValue = model.names.count)
            }
        val row = (available / model.names.count).coerceAtMost(HIGHEST_ROW).coerceAtLeast(least)
        val drawing = BarRowDrawing(model = model, content = content, layout = layout, text = text, colors = colors)
        Column {
            BarRows(
                categories = model.firstRows(shown),
                height = if (isComplete) row else least,
                drawing = drawing,
                selection = selection,
            )
            Spacer(Modifier.fillMaxWidth().height(axisHeight).drawBehind { layout.drawAxis(this, colors) })
            MoreCategories(model, model.firstRows(shown))
        }
    }
}

@Composable
private fun ColumnScope.BarRows(
    categories: IntRange,
    height: Dp,
    drawing: BarRowDrawing,
    selection: BarSelection?,
    modifier: Modifier = Modifier,
) {
    val layout = drawing.layout
    val rows =
        modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .plotBehind(layout, drawing.colors)
            .padding(bottom = layout.markHeight)
            .titleAbove(layout, drawing.colors)
    if (selection == null) {
        Column(rows) {
            categories.forEach { category -> Spacer(Modifier.fillMaxWidth().height(height).bars(category, drawing)) }
        }
    } else {
        LazyColumn(rows.weight(1f, fill = false)) {
            items(categories.count()) { category ->
                val isSelected = category == selection.category
                val description = drawing.model.sentence(category)
                val background = if (isSelected) drawing.colors.track else Color.Transparent
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .background(background)
                        .selectable(isSelected) { selection.onChoose(category.takeUnless { isSelected }) }
                        .semantics { contentDescription = description }
                        .height(height)
                        .bars(category, drawing, background),
                )
            }
        }
    }
}

private fun Modifier.plotBehind(
    layout: HorizontalBarLayout,
    colors: ChartColors,
): Modifier =
    drawWithCache {
        val plot = layout.turnedPlot(size.height)
        onDrawBehind { layout.drawBehind(scope = this, plot = plot, colors = colors) }
    }

private fun Modifier.titleAbove(
    layout: HorizontalBarLayout,
    colors: ChartColors,
): Modifier =
    drawWithCache {
        val title = layout.categoryTitle(size.height)
        onDrawWithContent {
            drawContent()
            title?.let { drawUpright(it, center = Offset(x = it.size.height / 2f, y = size.height / 2), colors) }
        }
    }

// The last times are the ones that matter now.
private fun BarChartModel.firstRows(count: Int): IntRange =
    if (names.isTime) names.count - count..<names.count else 0..<count

/** What all rows have in common. */
private data class BarRowDrawing(
    val model: BarChartModel,
    val content: BarChartContent,
    val layout: HorizontalBarLayout,
    val text: PlotText,
    val colors: ChartColors,
)

private fun Modifier.bars(
    category: Int,
    drawing: BarRowDrawing,
    background: Color = Color.Transparent,
): Modifier =
    drawWithCache {
        val (model, content, layout, text, colors) = drawing
        val name = layout.nameOf(model.names.labels[category])
        val radius = content.radius.toFloat()
        val marks =
            BarFrame(layout.rowArea(size.height), isHorizontal = true).marks(
                bars = model.bars(category),
                scales = layout.axes.map { it.values.scale },
                text = text,
                hasLabels = content.valueVisibility != ValueVisibility.NEVER,
                isStacked = model.isStacked,
            )
        val bars = marks.map { it.painted(radius = radius, isHorizontal = true, text = text, colors = colors) }
        onDrawBehind {
            name?.let {
                drawText(it, colors.quietText, Offset(x = layout.nameLeft, y = (size.height - it.size.height) / 2))
            }
            drawBars(bars, background)
        }
    }
