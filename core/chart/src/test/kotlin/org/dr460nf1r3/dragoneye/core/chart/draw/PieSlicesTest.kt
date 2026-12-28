package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.LIMITS
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.pieItems
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PieSlicesTest {
    private val text = plotText()
    private val measured = mutableListOf<List<String>>()

    @Test
    fun `only the label of a slice with space for it is measured`() {
        val slices = slicesOf(600.0, *DoubleArray(200) { 1.0 }, -3.0, labels = setOf(Part.NAME, Part.VALUE))

        assertEquals(201, slices.size)
        assertEquals(listOf(listOf("0", "600")), measured)
        assertEquals(listOf(0), slices.indices.filter { slices[it].label != null })
    }

    @Test
    fun `without labels nothing is measured`() {
        slicesOf(1.0, 2.0, labels = emptySet())

        assertEquals(emptyList<List<String>>(), measured)
    }

    @Test
    fun `a slice with the colour of a state has its mark, if it has space`() {
        val states = panelOf(options = LIMITS)

        val slices = slicesOf(60.0, 40.0, 1.0, labels = setOf(Part.NAME), panel = states)

        assertEquals(listOf(Severity.OK, Severity.OK, null), slices.map { it.state?.severity })
        assertEquals(listOf(true, true, false), slices.map { it.label != null })
    }

    @Test
    fun `the mark is more important than a label without space for both`() {
        val states = panelOf(options = LIMITS)

        val slices = slicesOf(1.0, labels = setOf(Part.NAME, Part.VALUE), panel = states, size = 60f)

        assertEquals(listOf(Severity.OK), slices.map { it.state?.severity })
        assertNull(slices.single().label)
    }

    private fun slicesOf(
        vararg values: Double,
        labels: Set<Part>,
        panel: Panel = panelOf(),
        size: Float = 300f,
    ): List<PieSlice> {
        val frame = pieFrame(Size(width = size, height = size), isDonut = true, thinnestRing = 20f)
        val fields = fieldsOf(*Array(values.size) { seriesOf("$it", listOf(values[it])) }, panel = panel)
        val items = pieItems(fields, PieChartContent(reduceWith()))
        return pieSlices(items = items, frame = frame, labels = labels, markSize = 10f) { lines ->
            measured += lines
            text.measureLines(lines)
        }
    }
}
