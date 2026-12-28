package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from packages/grafana-data/src/transformations/transformers/merge.test.ts of Grafana 13.4.0 (Apache-2.0). */
class MergeTest {
    private val long = frameOf(times("Time", 100, 150, 200), numbers("Temp", 1, 4, 5), name = "A")
    private val short = frameOf(times("Time", 100, 125, 126), numbers("Temp", -1, 2, 3), name = "B", refId = "B")
    private val both = listOf(times("Time", 100, 150, 200, 100, 125, 126), numbers("Temp", 1, 4, 5, -1, 2, 3))
    private val people =
        frameOf(
            texts("Country", "United States", "United States", "Mexico", "Germany", "Canada", "Canada"),
            texts("AgeGroup", "50 or over", "35 - 49", "0 - 17", "35 - 49", "35 - 49", "25 - 34"),
            numbers("Sum", 998, 1193, 1675, 146, 166, 219),
        )
    private val counts =
        frameOf(
            texts("AgeGroup", "0 - 17", "18 - 24", "25 - 34", "35 - 49", "50 or over"),
            numbers("Count", 1, 3, 2, 4, 2),
        )

    @Test
    fun `puts the rows of the series below each other`() {
        val third = frameOf(times("Time", 500), numbers("Temp", 2))

        assertEquals(listOf(Frame("merge-A-B", null, both)), listOf(long, short).after("merge"))
        assertEquals(
            listOf(Frame("test", null, both)),
            listOf(long, short).after(id = "merge", options = """{"refId": "test"}"""),
        )
        val three = listOf(times("Time", 100, 150, 200, 100, 125, 126, 500), numbers("Temp", 1, 4, 5, -1, 2, 3, 2))
        assertEquals(three, listOf(long, short, third).after("merge").single().fields)
    }

    @Test
    fun `a field that a frame does not have is missing there`() {
        val table = frameOf(times("Time", 1000), numbers("Temp", 1), numbers("Humidity", 10))
        val series = frameOf(times("Time", 1000), numbers("Temp", -1))
        val last = frameOf(times("Time", 500), numbers("Temp", 2), numbers("Humidity", 5))

        val expected =
            listOf(times("Time", 1000, 1000, 500), numbers("Temp", 1, -1, 2), numbers("Humidity", 10, null, 5))
        assertEquals(expected, listOf(table, series, last).after("merge").single().fields)
    }

    @Test
    fun `adds a row to each row with the same shared values`() {
        val expected =
            listOf(
                texts("Country", "United States", "United States", "Mexico", "Germany", "Canada", "Canada", null),
                texts("AgeGroup", "50 or over", "35 - 49", "0 - 17", "35 - 49", "35 - 49", "25 - 34", "18 - 24"),
                numbers("Sum", 998, 1193, 1675, 146, 166, 219, null),
                numbers("Count", 2, 4, 1, 4, 4, 2, 3),
            )

        assertEquals(expected, listOf(people, counts).after("merge").single().fields)
    }

    @Test
    fun `fills a row only once if the second table has the shared value several times`() {
        val expected =
            listOf(
                texts("AgeGroup", "0 - 17", "18 - 24", "25 - 34", "35 - 49", "50 or over", "35 - 49", "35 - 49"),
                numbers("Count", 1, 3, 2, 4, 2, null, null),
                texts("Country", "Mexico", null, "Canada", "United States", "United States", "Germany", "Canada"),
                numbers("Sum", 1675, null, 219, 1193, 998, 146, 166),
            )

        assertEquals(expected, listOf(counts, people).after("merge").single().fields)
    }

    @Test
    fun `combines three tables with other fields`() {
        val first = frameOf(times("Time", 100, 150, 200), numbers("Temp", 1, 4, 5), numbers("Humidity", 10, 14, 55))
        val second =
            frameOf(
                times("Time", 100, 125, 126),
                numbers("Temp", -1, 2, 3),
                flags("Enabled", listOf(true, false, true)),
            )
        val third = frameOf(times("Time", 100, 124, 149), numbers("Humidity", 22, 25, 30), numbers("Temp", 1, 4, 5))

        val expected =
            listOf(
                times("Time", 100, 150, 200, 100, 125, 126, 100, 124, 149),
                numbers("Temp", 1, 4, 5, -1, 2, 3, 1, 4, 5),
                numbers("Humidity", 10, 14, 55, null, null, null, 22, 25, 30),
                flags("Enabled", listOf(null, null, null, true, false, true, null, null, null)),
            )
        assertEquals(expected, listOf(first, second, third).after("merge").single().fields)
    }

    @Test
    fun `takes the options of the first field without its name and labels`() {
        val celsius = FieldOptions(unit = "celsius")
        val named = numbers("Temp", 1, 4, 5).copy(options = celsius).shownAs("Shown").labeled("a" to "b")
        val first = frameOf(times("Time", 100, 150, 200).shownAs("Random time"), named)
        val second =
            frameOf(times("Time", 100, 125, 126), numbers("Temp", -1, 2, 3).copy(options = FieldOptions(unit = "s")))

        val expected = listOf(both[0], both[1].copy(options = celsius))
        assertEquals(expected, listOf(first, second).after("merge").single().fields)
        assertEquals(both, listOf(long, second).after("merge").single().fields)
    }

    @Test
    fun `leaves out the frames without fields`() {
        val humidity = frameOf(times("Time", 100, 150, 200), numbers("Humidity", 6, 7, 8))

        assertEquals(long.fields, listOf(long, frameOf()).after("merge").single().fields)
        val expected = long.fields + numbers("Humidity", 6, 7, 8)
        assertEquals(expected, listOf(long, frameOf(), humidity).after("merge").single().fields)
        assertEquals(
            listOf(frameOf(refId = "T")),
            List(3) { frameOf() }.after(id = "merge", options = """{"refId": "T"}"""),
        )
    }

    @Test
    fun `only a single frame gets the static reference without a merge`() {
        val other = frameOf(numbers("Humidity", 6, 7), refId = "B")
        val options = """{"refId": "T-A"}"""

        assertEquals(listOf(long.copy(refId = "T-A")), listOf(long).after("merge", options))
        assertEquals(listOf(long), listOf(long).after("merge"))
        assertEquals(listOf(long, other), listOf(long, other).after("merge", options))
    }

    @Test
    fun `a value fills a gap but never replaces another value`() {
        val first = frameOf(texts("key", "a", "b"), numbers("y", null, 2))
        val second = frameOf(texts("key", "a"), numbers("z", 7))
        val third = frameOf(texts("key", "a", "b"), numbers("y", 5, 3))

        val expected = listOf(texts("key", "a", "b", "b"), numbers("y", 5, 2, 3), numbers("z", 7, null, null))
        assertEquals(expected, listOf(first, second, third).after("merge").single().fields)
    }

    @Test
    fun `a missing shared value is a value of its own`() {
        val gaps =
            frameOf(
                texts("key", "a", "a", null),
                numbers("x", null, 1, 5),
                numbers("y", 2, null, 6),
            )
        val values = frameOf(texts("key", "a", "a", "a", null), numbers("x", 1, 3, 1, null), numbers("z", 7, 8, 7, 9))

        val expected =
            listOf(
                texts("key", "a", "a", null, "a", null),
                numbers("x", null, 1, 5, 3, null),
                numbers("y", 2, null, 6, null, null),
                numbers("z", null, 7, null, 8, 9),
            )
        assertEquals(expected, listOf(gaps, values).after("merge").single().fields)
    }

    @Test
    fun `rows with NaN stay apart`() {
        val frame = frameOf(texts("key", "a", "a"), numbers("x", Double.NaN, Double.NaN))

        val expected = listOf(texts("key", "a", "a", "a", "a"), numbers("x", *Array(4) { Double.NaN }))
        assertEquals(expected, listOf(frame, frame).after("merge").single().fields)

        val first = frameOf(texts("key", "a"), numbers("x", Double.NaN), numbers("y", null))
        val second = frameOf(texts("key", "a"), numbers("x", Double.NaN), numbers("y", 1))
        val merged = listOf(first, second, frameOf(texts("key", "a"))).after("merge").single()
        assertEquals(numbers("y", null, 1), merged.fields.last())
    }
}
