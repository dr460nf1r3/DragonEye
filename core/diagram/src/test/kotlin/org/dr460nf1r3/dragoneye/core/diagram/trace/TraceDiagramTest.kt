package org.dr460nf1r3.dragoneye.core.diagram.trace

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TraceDiagramTest {
    @Test
    fun `says the root span, the duration and the errors`() {
        val quiet = purchase().run { copy(fields = fields.filter { it.name !in setOf("statusCode", "tags") }) }

        assertEquals(
            "Trace “gateway: POST /checkout”: 11 spans, 412\u00a0ms, 1 error",
            drawingOf(purchase()).description,
        )
        assertEquals("Trace “gateway: POST /checkout”: 11 spans, 412\u00a0ms", drawingOf(quiet).description)
    }

    @Test
    fun `each service has a colour of its own`() {
        val scene = drawingOf(purchase()).scene

        val colors = listOf("gateway", "shop", "stock").map(scene::colorOf)
        assertEquals(3, colors.toSet().size)
        assertNotEquals(colors.first(), scene.colorOf("payment"))
    }

    @Test
    fun `says what is missing`() {
        val empty = purchase().run { copy(fields = fields.map { it.copy(column = Column.Texts(emptyList())) }) }
        val withoutStart = purchase().run { copy(fields = fields.filter { it.name != "startTime" }) }

        assertEquals(Diagram.Message("No data"), diagram(panelOf(TracesContent), dataOf()))
        assertEquals(Diagram.Message("No data"), diagram(panelOf(TracesContent), dataOf(empty)))
        assertEquals(
            Diagram.Message("The frame “Trace” has no field “startTime”."),
            diagram(panelOf(TracesContent), dataOf(withoutStart)),
        )
    }

    private fun drawingOf(frame: Frame) = checkNotNull(diagram(panelOf(TracesContent), dataOf(frame))) as Diagram.Spans
}
