package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private val SPACE = Rect(left = 0f, top = 0f, right = 200f, bottom = 200f)
private const val EXACT = 0.01f
private val STATES =
    FieldOptions(
        color = FieldColor("thresholds", null),
        thresholds =
            Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(2.0, "red"))),
    )

/** The space of one category is 200 by 200 pixels, and the axis goes from -100 to 100. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarFrameTest {
    private val content = BARS.copy(barWidth = 0.5)
    private val text = plotText()

    @Test
    fun `an upright bar goes from zero to its value`() {
        marks(50.0).assertArea(Rect(left = 50f, top = 50f, right = 150f, bottom = 100f))
        marks(-50.0).assertArea(Rect(left = 50f, top = 100f, right = 150f, bottom = 150f))
    }

    @Test
    fun `a bar in a row goes to the right, or to the left below zero`() {
        marks(50.0, isRow = true).assertArea(Rect(left = 100f, top = 50f, right = 150f, bottom = 150f))
        marks(-50.0, isRow = true).assertArea(Rect(left = 50f, top = 50f, right = 100f, bottom = 150f))
    }

    @Test
    fun `a label is after the end of its bar`() {
        assertTrue(centerOf(marks(50.0).single()).y < 50f)
        assertTrue(centerOf(marks(-50.0).single()).y > 150f)
        assertTrue(centerOf(marks(50.0, isRow = true).single()).x > 150f)
        assertTrue(centerOf(marks(-50.0, isRow = true).single()).x < 50f)
        assertFalse(requireNotNull(marks(50.0).single().label).isInside)
    }

    @Test
    fun `a label without space after the bar is inside it`() {
        listOf(false, true).forEach { isRow ->
            val mark = marks(100.0, isRow = isRow).single()

            assertTrue(requireNotNull(mark.label).isInside)
            assertTrue(mark.area.contains(centerOf(mark)))
        }
    }

    @Test
    fun `the label of a part of a stack is in its middle, and a thin part has none`() {
        val marks = marks(60.0, 2.0, content = content.copy(stacking = Mode.NORMAL))

        assertEquals(0f, (centerOf(marks.first()) - marks.first().area.center).getDistance(), 1f)
        assertNull(marks.last().label)
    }

    @Test
    fun `a label that is wider than its bar is not there`() {
        assertNull(marks(50.0, content = content.copy(barWidth = 0.01)).single().label)
        assertNull(marks(50.0, isRow = true, content = content.copy(barWidth = 0.01)).single().label)
    }

    @Test
    fun `a bar with the colour of a state has its mark in the bar, at zero`() {
        val up = requireNotNull(stateOf(60.0))
        val down = requireNotNull(stateOf(-60.0))
        val row = requireNotNull(stateOf(60.0, isRow = true))

        assertEquals(listOf(Severity.CRITICAL, Severity.OK), listOf(up.severity, down.severity))
        assertTrue(up.isInside && down.isInside && row.isInside)
        assertTrue(up.center.y in 80f..100f)
        assertTrue(down.center.y in 100f..120f)
        assertTrue(row.center.x in 100f..120f)
    }

    @Test
    fun `the mark of a short bar is after its label`() {
        val mark = marks(3.0, options = STATES).single()
        val state = requireNotNull(mark.state)

        assertFalse(state.isInside)
        assertTrue(state.center.y + state.diameter / 2 < requireNotNull(mark.label).place.y)
    }

    @Test
    fun `a mark is not over the label of its bar`() {
        val mark = marks(24.0, 0.0, options = STATES, content = content.copy(stacking = Mode.NORMAL)).first()

        assertEquals(24f, mark.area.height, EXACT)
        assertNotNull(mark.label)
        assertNull(mark.state)
    }

    @Test
    fun `a bar without a state or without space has no mark`() {
        assertNull(marks(60.0).single().state)
        assertNull(marks(60.0, options = STATES, content = content.copy(barWidth = 0.01)).single().state)
    }

    private fun stateOf(
        value: Double,
        isRow: Boolean = false,
    ) = marks(value, isRow = isRow, options = STATES).single().state

    @Test
    fun `the direction follows the size of the panel and the length of the names`() {
        val short = listOf("a", "b", "c")
        val long = List(6) { "a-host-with-a-long-name-$it" }

        assertFalse(isHorizontal(short, Size(width = 400f, height = 200f)))
        assertTrue(isHorizontal(short, Size(width = 200f, height = 400f)))
        assertTrue(isHorizontal(long, Size(width = 400f, height = 200f)))
        assertFalse(isHorizontal(long, Size(width = 400f, height = 200f), Orientation.VERTICAL))
        assertTrue(isHorizontal(short, Size(width = 400f, height = 200f), Orientation.HORIZONTAL))
    }

    @Test
    fun `times always go to the right themselves`() {
        val model = modelOf(content, "Time" to Column.Times(listOf(0L, 1L)), "a" to Column.Numbers(listOf(1.0, 2.0)))

        assertFalse(model.isHorizontal(content, Size(width = 200f, height = 400f), text))
    }

    @Test
    fun `a category has space for its thinnest bar, for a finger and for values that are always there`() {
        val model = modelOf(content, "a" to Column.Texts(listOf("x")), "b" to Column.Numbers(listOf(123_456.0)))
        val always = content.copy(valueVisibility = ValueVisibility.ALWAYS)

        assertEquals(32f, model.neededSpace(content, text, isHorizontal = false), EXACT)
        assertTrue(model.neededSpace(always, text, isHorizontal = false) > 60f)
    }

    @Test
    fun `the lines behind a text end at it, but only if the text is not on the bar`() {
        val outside = pixelsWith(marks(50.0, options = STATES).single())
        val inside = pixelsWith(marks(100.0).single())

        assertEquals(Color.Transparent, outside.first)
        assertEquals(Color.Red, outside.second)
        assertEquals(Color.Red, inside.first)
    }

    // The colours at the left edge of the label and at the left edge of the space, which was red before.
    private fun pixelsWith(mark: BarMark): Pair<Color, Color> {
        val image = ImageBitmap(width = SPACE.width.toInt(), height = SPACE.height.toInt())
        val painted =
            mark.painted(radius = 0f, isHorizontal = false, text = text, colors = ChartColors(lightColorScheme()))
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(image),
            size = SPACE.size,
        ) {
            drawRect(Color.Red)
            drawBars(listOf(painted.copy(area = Path(), line = Path())))
        }
        val label = requireNotNull(mark.label).area
        return image.toPixelMap().run {
            get(x = label.left.toInt(), y = label.top.toInt()) to get(x = 0, y = label.top.toInt())
        }
    }

    private fun isHorizontal(
        names: List<String>,
        size: Size,
        orientation: Orientation = Orientation.AUTO,
    ): Boolean {
        val chosen = content.copy(orientation = orientation)
        return modelOf(chosen, "a" to Column.Texts(names), "b" to Column.Numbers(names.map { 1.0 }))
            .isHorizontal(chosen, size, text)
    }

    private fun marks(
        vararg values: Double,
        isRow: Boolean = false,
        content: BarChartContent = this.content,
        options: FieldOptions = FieldOptions(),
    ): List<BarMark> {
        val numbers = values.mapIndexed { index, value -> "v$index" to Column.Numbers(listOf(value)) }
        val names = "a" to Column.Texts(listOf("x"))
        val model = modelOf(content, names, *numbers.toTypedArray(), options = options)
        return BarFrame(SPACE, isHorizontal = isRow).marks(
            bars = model.bars(0),
            scales = listOf(LinearScale(Bounds(min = -100.0, max = 100.0))),
            text = text,
            hasLabels = true,
            isStacked = model.isStacked,
        )
    }

    private fun modelOf(
        content: BarChartContent,
        vararg columns: Pair<String, Column>,
        options: FieldOptions = FieldOptions(),
    ): BarChartModel {
        val frame = Frame(refId = "A", name = null, fields = columns.map { (name, column) -> columnOf(name, column) })
        val result = barChart(fieldsOf(frame, panel = panelOf(content, options)), content, ENGLISH_UTC)
        return (result as BarChartResult.Ready).model
    }

    private fun centerOf(mark: BarMark): Offset =
        requireNotNull(mark.label).run { place + Offset(x = text.size.width / 2f, y = text.size.height / 2f) }

    private fun List<BarMark>.assertArea(expected: Rect) {
        val actual = single().area
        assertEquals(0f, (expected.topLeft - actual.topLeft).getDistance(), EXACT)
        assertEquals(0f, (expected.bottomRight - actual.bottomRight).getDistance(), EXACT)
    }
}
