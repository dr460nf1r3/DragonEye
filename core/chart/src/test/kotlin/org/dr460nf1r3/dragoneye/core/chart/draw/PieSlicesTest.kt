package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.pieItems
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PieSlicesTest {
    private val frame = pieFrame(Size(width = 300f, height = 300f), isDonut = false, thinnestRing = 20f)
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

    private fun slicesOf(
        vararg values: Double,
        labels: Set<Part>,
    ): List<PieSlice> {
        val fields = fieldsOf(*Array(values.size) { seriesOf("$it", listOf(values[it])) })
        return pieSlices(pieItems(fields, PieChartContent(reduceWith())), frame, labels) { lines ->
            measured += lines
            text.measureLines(lines)
        }
    }
}
