package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame.Type
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The formats of series.
 *
 * Some cases are ported from public/app/features/transformers/prepareTimeSeries/prepareTimeSeries.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class PrepareTimeSeriesTest {
    private val sixTimes = times("time", 1, 2, 3, 4, 5, 6)
    private val count = numbers("count", 10, 20, 30, 40, 50, 60)

    @Test
    fun `makes a frame for each number field of a wide frame`() {
        val more = numbers("more", 2, 3, 4, 5, 6, 7)

        assertEquals(
            listOf(
                frameOf(sixTimes, count, name = "wide").copy(type = Type.TIME_SERIES_MULTI),
                frameOf(sixTimes, more, name = "wide").copy(type = Type.TIME_SERIES_MULTI),
            ),
            listOf(frameOf(sixTimes, count, more, name = "wide")).inFormat("multi"),
        )
    }

    @Test
    fun `the values of a text field are labels`() {
        val frames =
            listOf(
                frameOf(
                    times("time", 1, 1, 2, 2),
                    texts("region", "a", "b", "a", "b"),
                    numbers("count", 10, 20, 30, 40),
                    numbers("more", 2, 3, 4, 5),
                    name = "wide",
                ),
            ).inFormat("multi")

        assertEquals(
            listOf(
                numbers("count", 10, 30).labeled("region" to "a"),
                numbers("count", 20, 40).labeled("region" to "b"),
                numbers("more", 2, 4).labeled("region" to "a"),
                numbers("more", 3, 5).labeled("region" to "b"),
            ),
            frames.map { it.fields.last() },
        )
        assertEquals(List(4) { times("time", 1, 2) }, frames.map { it.fields.first() })
        assertEquals(List(4) { "wide" }, frames.map { it.name })
    }

    @Test
    fun `each frame keeps its own times`() {
        val another = numbers("another", 2, 3, 4, 5, 6, 7)
        val wide = frameOf(sixTimes, count, another, name = "wide")
        val long = frameOf(times("time", 4, 5), numbers("value", 2, 3), name = "long", refId = "B")

        val expected = listOf(frameOf(sixTimes, another, name = "wide"), frameOf(sixTimes, count, name = "wide"), long)
        assertEquals(expected.map { it.copy(type = Type.TIME_SERIES_MULTI) }, listOf(wide, long).inFormat("multi"))
    }

    @Test
    fun `a frame with one series only gets its type`() {
        val source = listOf(frameOf(sixTimes, count), frameOf(sixTimes, count, refId = "B"))

        assertEquals(source.map { it.copy(type = Type.TIME_SERIES_MULTI) }, source.inFormat("multi"))
    }

    @Test
    fun `a frame without a time gives nothing`() {
        val source = listOf(frameOf(texts("text", "a", "z"), texts("text", "a", "z")), frameOf(count))

        assertEquals(emptyList<Frame>(), source.inFormat("multi"))
        assertEquals(emptyList<Frame>(), source.inFormat("long"))
        assertEquals(emptyList<Frame>(), emptyList<Frame>().inFormat("wide"))
    }

    @Test
    fun `turns a long frame into a frame for each series`() {
        val expected =
            listOf(
                frameOf(times("time", 1, 2, 3), numbers("speed", 4, 6, 8).labeled("sensor" to "a")),
                frameOf(times("time", 1, 2, 3), numbers("speed", 5, 7, 9).labeled("sensor" to "b")),
            ).map { it.copy(type = Type.TIME_SERIES_MULTI) }

        assertEquals(expected, listOf(LONG).inFormat("multi"))
        assertEquals(expected, listOf(LONG).inFormat("many"))
    }

    @Test
    fun `turns a long frame into one wide frame`() {
        val expected =
            frameOf(
                times("time", 1, 2, 3).labeled("sensor" to "a"),
                numbers("speed", 4, 6, 8).labeled("sensor" to "a"),
                numbers("speed", 5, 7, 9).labeled("sensor" to "b"),
            )

        val wide = listOf(LONG).inFormat("wide").single()
        assertEquals(expected.fields, wide.fields)
        assertEquals(Type.TIME_SERIES_WIDE, wide.type)
        assertEquals(listOf(wide), listOf(LONG).after(PREPARE))
    }

    @Test
    fun `joins wide frames by their time`() {
        val wide =
            listOf(
                frameOf(times("time", 1, 2), numbers("a", 10, 20)),
                frameOf(times("time", 2, 3), numbers("b", 30, 40)),
            ).inFormat("wide").single()

        assertEquals(
            listOf(times("time", 1, 2, 3), numbers("a", 10, 20, null), numbers("b", null, 30, 40)),
            wide.fields,
        )
    }

    @Test
    fun `a long frame has a row for each time and each set of labels`() {
        val wide =
            frameOf(
                times("time", 2, 1),
                numbers("b", 1, 2).labeled("job" to "x"),
                numbers("a", 3, 4).labeled("job" to "x"),
                numbers("b", 5, 6).labeled("job" to "y"),
                flags("up", listOf(true, null)),
                name = "wide",
            )

        val expected =
            frameOf(
                times("time", 1, 1, 2, 2),
                numbers("a", 4, null, 3, null),
                numbers("b", 2, 6, 1, 5),
                texts("job", "x", "y", "x", "y"),
                texts("up", null, null, "true", "true"),
                name = "wide",
            ).copy(type = Type.TIME_SERIES_LONG)
        assertEquals(listOf(expected), listOf(wide).inFormat("long"))
    }

    @Test
    fun `a set of labels without a field has a gap in a long frame`() {
        val source =
            frameOf(
                times("time", 1, 2),
                numbers("a", 1, 2).labeled("job" to "x"),
                numbers("b", 3, 4).labeled("job" to "y"),
            )

        val fields = listOf(source).inFormat("long").single().fields
        assertEquals(numbers("a", 1, null, 2, null), fields.first { it.name == "a" })
        assertEquals(numbers("b", null, 3, null, 4), fields.first { it.name == "b" })
    }

    @Test
    fun `a missing value stays a gap, and a series that does not exist gives no frame`() {
        val source =
            frameOf(
                times("time", 1, 2),
                numbers("a", 1, null).labeled("job" to "x"),
                numbers("b", 3, 4).labeled("job" to "y"),
            )

        assertEquals(
            listOf(numbers("a", 1, null).labeled("job" to "x"), numbers("b", 3, 4).labeled("job" to "y")),
            listOf(source).inFormat("multi").map { it.fields.last() },
        )
    }

    private fun List<Frame>.inFormat(format: String): List<Frame> =
        after(PREPARE, options = """{"format": "$format"}""")

    private companion object {
        const val PREPARE = "prepareTimeSeries"
        val LONG =
            frameOf(
                times("time", 1, 1, 2, 2, 3, 3),
                numbers("speed", 4, 5, 6, 7, 8, 9),
                texts("sensor", "a", "b", "a", "b", "a", "b"),
            ).copy(type = Type.TIME_SERIES_LONG)
    }
}
