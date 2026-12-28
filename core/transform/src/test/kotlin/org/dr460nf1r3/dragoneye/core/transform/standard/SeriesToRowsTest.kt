package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/seriesToRows.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class SeriesToRowsTest {
    private val first = frameOf(times("Time", 100, 150, 200), numbers("Temp", 1, 4, 5), name = "A")
    private val second = frameOf(times("Time", 100, 125, 126), numbers("Temp", -1, 2, 3), name = "B", refId = "B")
    private val rows =
        listOf(
            times("Time", 200, 150, 126, 125, 100, 100),
            texts("Metric", "A", "A", "B", "B", "A", "B"),
            numbers("Value", 5, 4, 3, 2, 1, -1),
        )

    @Test
    fun `puts all series into one with the newest row first`() {
        assertEquals(listOf(Frame("seriesToRows-A-B", null, rows)), listOf(first, second).after(id = "seriesToRows"))
        val named = listOf(first, second).after(id = "seriesToRows", options = """{"refId": "test"}""")
        assertEquals(listOf(Frame("test", null, rows)), named)
    }

    @Test
    fun `changes a single series too and leaves out an empty one`() {
        val single = frameOf(times("Time", 1000), numbers("Temp", 1).labeled("host" to "a", "job" to "b"))
        val empty = frameOf(times("Time"), numbers("Temp"), name = "E")

        val expected =
            listOf(times("Time", 1000), texts("Metric", """Temp {host="a", job="b"}"""), numbers("Value", 1))
        assertEquals(expected, listOf(single, empty).after("seriesToRows").single().fields)
    }

    @Test
    fun `takes the options of the first series without its names`() {
        val celsius = FieldOptions(unit = "celsius")
        val temperature = numbers("Temp", 1, 4, 5).copy(options = celsius, displayName = "source").shownAs("Temp")
        val named = frameOf(times("Time", 100, 150, 200).shownAs("Random time"), temperature, name = "A")

        val expected = rows.dropLast(1) + rows.last().copy(options = celsius)
        assertEquals(expected, listOf(named, second).after("seriesToRows").single().fields)
        val other = second.copy(fields = listOf(second.fields[0], second.fields[1].copy(options = celsius)))
        assertEquals(rows, listOf(first, other).after("seriesToRows").single().fields)
    }

    @Test
    fun `values in front of the times stay there and give the order`() {
        val turned = frameOf(numbers("Temp", 1, 5), times("Time", 100, 150), name = "A")

        val expected = listOf(numbers("Value", 5, 1), times("Time", 150, 100), texts("Metric", "A", "A"))
        assertEquals(expected, listOf(turned).after("seriesToRows").single().fields)
    }

    @Test
    fun `a table or times without an order stay as they are`() {
        val table = frameOf(texts("Name", "a", "b"), numbers("Value", 1, 2))
        val unordered = frameOf(times("Time", 2, 1), numbers("Value", 1, 2))

        assertEquals(
            listOf(table.copy(refId = "T-A")),
            listOf(table).after(id = "seriesToRows", options = """{"refId": "T-A"}"""),
        )
        assertEquals(listOf(unordered, first), listOf(unordered, first).after("seriesToRows"))
    }
}
