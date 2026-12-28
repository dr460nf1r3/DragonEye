package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FlameGraphDiagramTest {
    @Test
    fun `says the total and the functions with the highest own cost`() {
        assertEquals(
            "Flame graph. Total: 4 s. Highest own values: database/sql.(*DB).Query 1.25 s, " +
                "runtime.scanobject 600 ms, encoding/json.Unmarshal 400 ms, " +
                "crypto/tls.(*Conn).Read 350 ms, runtime.greyobject 300 ms",
            descriptionOf(shopProfile()),
        )
    }

    @Test
    fun `says both totals of a comparison`() {
        val frame =
            halfProfile().with(laterValues = listOf(80, 40), laterOwn = listOf(40, 40))

        assertEquals(
            "Flame graph. Total: 100 before, 80 after. Highest own values: total 50, f 50",
            descriptionOf(frame),
        )
    }

    @Test
    fun `a result without costs has no picture`() {
        val empty = Diagram.Message("No data")

        assertEquals(empty, diagram(panelOf(FlameGraphContent()), dataOf()))
        assertEquals(empty, diagramOf(profileFrame(levels = emptyList(), values = emptyList())))
        assertEquals(empty, diagramOf(profileFrame(levels = listOf(0), values = listOf(0))))
    }

    @Test
    fun `a comparison with an empty side has the colour of no change`() {
        val full = listOf(100, 50)
        val none = listOf(0, 0)
        val sides = listOf(halfProfile().with(laterValues = none, laterOwn = none), profileOf(none).with(full, full))

        val colors = sides.map { sceneOf(it).run { colorOf(call = 1, colors = FlameColors.VALUE, focus = null) } }

        val same = sceneOf(halfProfile().with(laterValues = full, laterOwn = full))
        val neutral = same.colorOf(call = 1, colors = FlameColors.VALUE, focus = null)
        assertEquals(listOf(neutral, neutral), colors)
    }

    @Test
    fun `says what a wrong result needs`() {
        val frame = profileFrame(levels = listOf(0), values = listOf(1))
        val wrong = frame.fields.map { if (it.name == "self") fieldOf("self", Column.Texts(listOf("a"))) else it }

        assertEquals(
            Diagram.Message("The frame “profile” has no field “level”."),
            diagramOf(frame.copy(fields = frame.fields.drop(1))),
        )
        assertEquals(Diagram.Message("The field “self” has no numbers."), diagramOf(frame.copy(fields = wrong)))
    }

    private fun profileOf(values: List<Int>) = profileFrame(levels = listOf(0, 1), values = values, own = values)

    private fun sceneOf(frame: Frame) = (checkNotNull(diagramOf(frame)) as Diagram.Flames).scene

    private fun descriptionOf(frame: Frame) = (checkNotNull(diagramOf(frame)) as Diagram.Flames).description

    private fun diagramOf(frame: Frame) = diagram(panelOf(FlameGraphContent()), dataOf(frame))
}
