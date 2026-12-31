package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.barePlotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.drawAllSeries
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.drawValueLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.hasDashes
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.panel.isInLegend
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.util.Locale

/** A time series panel for a place that has no composition, for example a widget. It has no notices and no cursor. */
public class ChartPicture internal constructor(
    public val title: String,
    /** The lines that the legend can have and that have a value, in the order of the panel. */
    public val lines: List<Line>,
    private val model: TimeSeriesModel,
    private val region: Region,
) {
    /** One line with its last value. */
    public class Line internal constructor(
        public val name: String,
        public val value: String,
        internal val color: ChartColor,
    ) {
        /** The state that the colour of the line stands for, or null if it only tells the lines apart. */
        public val severity: Severity? get() = color.severity
        public val isDashed: Boolean get() = color.hasDashes()

        public fun colorIn(look: Look): Color = look.colorOf(ChartColors(look.scheme).colorOf(color))
    }

    /** An old chart is grey, because its colours could look like the state of now. */
    public class Look(
        internal val scheme: ColorScheme,
        private val isOld: Boolean = false,
    ) {
        private val filter = ColorMatrix().apply { setToSaturation(0f) }
        internal val paint = Paint().also { if (isOld) it.colorFilter = ColorFilter.colorMatrix(filter) }

        internal fun colorOf(color: Color): Color =
            if (isOld) {
                val grey = filter[0, 0] * color.red + filter[0, 1] * color.green + filter[0, 2] * color.blue
                Color(red = grey, green = grey, blue = grey, alpha = color.alpha)
            } else {
                color
            }
    }

    /**
     * Draws the chart into a new image of this [size]. The [density] decides how large a text and a line are in it.
     * Without [hasAxes] the chart fills the image, for a place that is too low for labels.
     */
    public fun draw(
        size: IntSize,
        density: Density,
        fonts: FontFamily.Resolver,
        look: Look,
        hasAxes: Boolean,
    ): ImageBitmap {
        val measurer =
            TextMeasurer(
                defaultFontFamilyResolver = fonts,
                defaultDensity = density,
                defaultLayoutDirection = LayoutDirection.Ltr,
                defaultLocaleList = LocaleList(region.locale.toLanguageTag()),
            )
        val text = PlotText(measurer, Typography().labelSmall, density)
        val space = Size(width = size.width.toFloat(), height = size.height.toFloat())
        val layout =
            if (hasAxes) {
                plotLayout(model = model, size = space, labels = TimePlaceLabels(region), text = text)
            } else {
                barePlotLayout(model = model, size = space, text = text)
            }
        val colors = ChartColors(look.scheme)
        val image = ImageBitmap(width = size.width, height = size.height)
        CanvasDrawScope()
            .draw(density = density, layoutDirection = LayoutDirection.Ltr, canvas = Canvas(image), size = space) {
                inLayer(look.paint) {
                    if (hasAxes) drawGrid(layout, colors)
                    drawThresholds(layout, colors)
                    drawValueLabels(layout, colors)
                    drawAllSeries(layout, colors)
                    drawPlaceLabels(layout, colors)
                }
            }
        return image
    }
}

internal fun DrawScope.inLayer(
    paint: Paint,
    content: DrawScope.() -> Unit,
) {
    drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), paint) }
    content()
    drawIntoCanvas { it.restore() }
}

/** The chart of a time series panel. Another panel has no lines. The errors are the ones of [shownValues]. */
public fun PanelReading.picture(locale: Locale = Locale.getDefault()): Outcome<ChartPicture> =
    checked { refused ->
        val region = Region(locale, zone)
        val fields =
            if (panel.content is PanelContent.TimeSeries) {
                panelFields(panel = panel, data = data, region = region, refused = refused)
            } else {
                emptyList()
            }
        val model = timeSeriesModel(fields, range.start.toEpochMilli()..range.end.toEpochMilli())
        ChartPicture(
            title = panel.title,
            lines = model.series.filter { it.field.isInLegend() }.mapNotNull { it.toLine() },
            model = model,
            region = region,
        )
    }

private fun ChartSeries.toLine(): ChartPicture.Line? {
    val numbers = samples.map { it.value }
    return if (numbers.all { it == null }) {
        null
    } else {
        ChartPicture.Line(
            name = field.name,
            value = field.calculatedText(numbers, Calculation.Standard.LAST_NOT_NULL),
            color = color,
        )
    }
}
