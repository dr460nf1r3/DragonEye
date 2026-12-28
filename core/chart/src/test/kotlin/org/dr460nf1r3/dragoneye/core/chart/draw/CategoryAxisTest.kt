package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private val SIZE = Size(width = 400f, height = 200f)
private const val EXACT = 0.5f
private val PLACES = -500L..1500L

/** The settings of the field with the categories, as prepConfig of Grafana 13.4.0 reads them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CategoryAxisTest {
    private val text = plotText()
    private val gap = text.pixels(6.dp)
    private val hidden = Axis(placement = Placement.HIDDEN, label = "Host")
    private val titled = Axis(label = "Host")

    @Test
    fun `a hidden axis has no names, and the upright bars get its space`() {
        val (plain, without) = listOf(null, hidden).map { VerticalBarLayout(modelOf(it), SIZE, text) }

        assertEquals(2, plain.plot(PLACES, BARS).timeLabels.size)
        assertEquals(0, without.plot(PLACES, BARS).timeLabels.size)
        assertNull(without.title)
        assertEquals(SIZE.height - text.lineHeight / 2, without.area.bottom, EXACT)
        assertEquals(SIZE.height - text.lineHeight - gap, plain.area.bottom, EXACT)
    }

    @Test
    fun `the label of the axis is in its own line below the names`() {
        val layout = VerticalBarLayout(modelOf(titled), SIZE, text)

        assertEquals("Host", layout.title?.run { layoutInput.text.text })
        assertEquals(SIZE.height - 2 * (text.lineHeight + gap), layout.area.bottom, EXACT)
    }

    @Test
    fun `an empty label takes no space`() {
        val (plain, empty) = listOf(null, Axis(label = "")).map { VerticalBarLayout(modelOf(it), SIZE, text) }

        assertNull(empty.title)
        assertEquals(plain.area, empty.area)
    }

    @Test
    fun `rows start at the edge without the names, and after the label with it`() {
        val (plain, without, with) =
            listOf(null, hidden, titled).map { HorizontalBarLayout(modelOf(it), SIZE.width, text).rowArea(10f).left }

        assertEquals(0f, without, EXACT)
        assertEquals(plain + text.lineHeight + gap, with, EXACT)
    }

    @Test
    fun `hidden names do not turn the bars`() {
        val names = List(6) { "a-host-with-a-long-name-$it" }

        assertTrue(modelOf(null, names).isHorizontal(BARS, SIZE, text))
        assertFalse(modelOf(hidden, names).isHorizontal(BARS, SIZE, text))
    }

    private fun modelOf(
        axis: Axis?,
        names: List<String> = listOf("a", "bb"),
    ): BarChartModel {
        val options = FieldOptions(graph = axis?.let { GraphStyle(axis = it) })
        val rule = FieldRules.Override(FieldRules.Matcher.ByName("name"), options)
        val table = tableOf("name" to Column.Texts(names), "x" to Column.Numbers(names.map { 1.0 }))
        val result = barChart(fieldsOf(table, panel = panelOf(BARS, overrides = listOf(rule))), BARS, ENGLISH_UTC)
        return (result as BarChartResult.Ready).model
    }
}
