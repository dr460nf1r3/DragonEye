package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.pieOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PieFrameTest {
    private val pie = pieFrame(Size(width = 300f, height = 206f), isDonut = false, thinnestRing = 20f)
    private val donut = pieFrame(Size(width = 300f, height = 206f), isDonut = true, thinnestRing = 20f)
    private val halves = itemsOf(50.0, 25.0, 25.0)

    @Test
    fun `the pie is round, and its largest slice has space to grow`() {
        assertEquals(Offset(x = 150f, y = 103f), pie.center)
        assertEquals(100f, pie.outer, 0.1f)
        assertEquals(0f, pie.inner, 0f)
    }

    @Test
    fun `a ring has a third of the radius but is never too thin`() {
        assertEquals(donut.outer * 2 / 3, donut.inner, 0.1f)
        val small = pieFrame(Size(width = 41.2f, height = 41.2f), isDonut = true, thinnestRing = 15f)
        assertEquals(5f, small.inner, 0.1f)
        val tiny = pieFrame(Size(width = 4f, height = 4f), isDonut = true, thinnestRing = 15f)
        assertEquals(0f, tiny.inner, 0f)
    }

    @Test
    fun `the first slice starts at the top and goes clockwise`() {
        val places =
            listOf(
                Offset(x = 5f, y = -50f),
                Offset(x = 50f, y = 0f),
                Offset(x = -50f, y = 10f),
                Offset(x = -5f, y = -50f),
            )

        assertEquals(listOf("0", "0", "1", "2"), places.map { pie.nameAt(it, halves) })
    }

    @Test
    fun `a touch outside the ring has no slice`() {
        assertNull(pie.itemAt(pie.center + Offset(x = 101f, y = 0f), halves))
        assertNull(donut.itemAt(donut.center + Offset(x = 60f, y = 0f), halves))
        assertEquals("0", donut.nameAt(Offset(x = 70f, y = 0f), halves))
        assertNull(pie.itemAt(pie.center + Offset(x = 50f, y = 0f), itemsOf(0.0, -1.0)))
    }

    @Test
    fun `a label is in the middle of its slice`() {
        val first = pie.labelCenter(halves[0]) - pie.center
        assertEquals(58.3f, first.x, 0.1f)
        assertEquals(0f, first.y, 0.1f)
        val ring = donut.labelCenter(halves[0]) - donut.center
        assertEquals(83.3f, ring.x, 0.1f)
    }

    @Test
    fun `a label must fit into its slice`() {
        assertTrue(pie.holds(halves[0], Size(width = 60f, height = 20f)))
        assertFalse(pie.holds(halves[0], Size(width = 90f, height = 20f)))
        assertFalse(pie.holds(halves[1], Size(width = 60f, height = 60f)))
        assertFalse(donut.holds(halves[0], Size(width = 60f, height = 20f)))
        assertTrue(donut.holds(halves[0], Size(width = 20f, height = 12f)))
    }

    @Test
    fun `a slice around almost everything does not lose its label over the rest`() {
        val most = itemsOf(95.0, 5.0).first()

        assertTrue(pie.holds(most, Size(width = 60f, height = 20f)))
        assertFalse(pie.holds(most, Size(width = 150f, height = 60f)))
    }

    /** Ported from public/app/plugins/panel/piechart/PieChartPanel.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
    @Test
    fun `a slice below the smallest angle has no label`() {
        val items = itemsOf(990.0, 10.0)

        assertEquals(listOf(true, false), items.map { pie.holds(it, Size(width = 1f, height = 1f)) })
    }

    private fun itemsOf(vararg values: Double): List<PieItem> {
        val content = PieChartContent(reduceWith(), order = PieChartContent.Order.NONE)
        val frames = values.mapIndexed { index, value -> seriesOf("$index", listOf(value)) }
        return pieOf(fieldsOf(*frames.toTypedArray(), panel = panelOf(content)), content).items
    }

    private fun PieFrame.nameAt(
        distance: Offset,
        items: List<PieItem>,
    ): String? = itemAt(center + distance, items)?.run { value.name }
}
