package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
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
 * Ported from packages/grafana-data/src/transformations/transformers/joinByField.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class JoinByFieldTest {
    private val even =
        frameOf(
            times("time", 3_000, 4_000, 5_000, 6_000),
            numbers("temperature", 10.3, 10.4, 10.5, 10.6),
            numbers("humidity", 10_000.3, 10_000.4, 10_000.5, 10_000.6),
            name = "even",
        )
    private val odd =
        frameOf(
            times("time", 1_000, 3_000, 5_000, 7_000),
            numbers("temperature", 11.1, 11.3, 11.5, 11.7),
            numbers("humidity", 11_000.1, 11_000.3, 11_000.5, 11_000.7),
            name = "odd",
            refId = "B",
        )
    private val fact = frameOf(texts("GA", "a"), texts("PA", "x"), numbers("Val", 1))
    private val lookupGa = frameOf(texts("GA", "a"), texts("GA_TEXT", "Alpha"), refId = "B")
    private val lookupPa = frameOf(texts("PA", "x"), texts("PA_TEXT", "Ex"), refId = "C")
    private val star = listOf(fact, lookupGa, lookupPa)

    @Test
    fun `joins by time and takes the reference of the options`() {
        val expected =
            listOf(
                times("time", 1_000, 3_000, 4_000, 5_000, 6_000, 7_000),
                numbers("temperature", null, 10.3, 10.4, 10.5, 10.6, null).labeled("name" to "even"),
                numbers("humidity", null, 10_000.3, 10_000.4, 10_000.5, 10_000.6, null).labeled("name" to "even"),
                numbers("temperature", 11.1, 11.3, null, 11.5, null, 11.7).labeled("name" to "odd"),
                numbers("humidity", 11_000.1, 11_000.3, null, 11_000.5, null, 11_000.7).labeled("name" to "odd"),
            )

        val options = """{"byField": "time", "refId": "test"}"""
        assertEquals(listOf(Frame("test", null, expected)), listOf(even, odd).after("joinByField", options))
        assertEquals(listOf(Frame("test", null, expected)), listOf(even, odd).after("seriesToColumns", options))
        val reversed = even.copy(fields = even.fields.map { it.copy(column = it.column.reversed()) })
        assertEquals(expected, listOf(reversed, odd).after("joinByField", options).single().fields)
    }

    @Test
    fun `joins by a number and names itself after its frames`() {
        val expected =
            listOf(
                numbers("temperature", 10.3, 10.4, 10.5, 10.6, 11.1, 11.3, 11.5, 11.7),
                times("time", 3_000, 4_000, 5_000, 6_000, null, null, null, null).labeled("name" to "even"),
                numbers("humidity", 10_000.3, 10_000.4, 10_000.5, 10_000.6, null, null, null, null)
                    .labeled("name" to "even"),
                times("time", null, null, null, null, 1_000, 3_000, 5_000, 7_000).labeled("name" to "odd"),
                numbers("humidity", null, null, null, null, 11_000.1, 11_000.3, 11_000.5, 11_000.7)
                    .labeled("name" to "odd"),
            )

        val joined = listOf(even, odd).after(id = "joinByField", options = """{"byField": "temperature"}""")
        assertEquals(listOf(Frame("joinByField-A-B", null, expected)), joined)
    }

    @Test
    fun `finds the field by the name that it shows`() {
        val shown = even.copy(fields = even.fields.map { if (it.name == "time") it.shownAs("When") else it })
        val other = odd.copy(fields = odd.fields.map { if (it.name == "time") it.shownAs("When") else it })

        val joined =
            listOf(shown, other)
                .after(id = "joinByField", options = """{"byField": "When", "mode": "inner"}""")
                .single()
        assertEquals(times("time", 3_000, 5_000).shownAs("When"), joined.fields.first())
    }

    @Test
    fun `an outer join leaves out a frame without fields and an inner join is empty`() {
        val series =
            listOf("A", "C").map { frameOf(times("time", 1, 2, 3), numbers("temperature", 10, 11, 12), name = it) }
        val frames = listOf(series.first(), frameOf(name = "B"), series.last())
        val outer = frames.after(id = "joinByField", options = """{"byField": "time"}""").single()
        val inner = frames.after(id = "joinByField", options = """{"byField": "time", "mode": "inner"}""").single()

        val columns =
            listOf(times("time", 1, 2, 3)) +
                listOf("A", "C").map { numbers("temperature", 10, 11, 12).labeled("name" to it) }
        assertEquals(columns, outer.fields)
        assertEquals(listOf(0, 0, 0), inner.fields.map { it.column.size })
    }

    @Test
    fun `inner joins by a number`() {
        val other = odd.copy(fields = listOf(odd.fields[0], numbers("temperature", 11.1, 10.3, 10.5, 11.7)))

        val joined =
            listOf(even, other)
                .after(id = "joinByField", options = """{"byField": "temperature", "mode": "inner"}""")
                .single()
        val expected =
            listOf(
                numbers("temperature", 10.3, 10.5),
                times("time", 3_000, 5_000).labeled("name" to "even"),
                numbers("humidity", 10_000.3, 10_000.5).labeled("name" to "even"),
                times("time", 3_000, 5_000).labeled("name" to "odd"),
            )
        assertEquals(expected, joined.fields)
    }

    @Test
    fun `a field that no frame has gives no rows`() {
        val joined = listOf(even, odd).after(id = "joinByField", options = """{"byField": "other"}""")

        assertEquals(listOf(Frame("joinByField-A-B", null, emptyList())), joined)
    }

    @Test
    fun `a single frame only takes the static reference`() {
        assertEquals(
            listOf(even.copy(refId = "T-A")),
            listOf(even).after(id = "joinByField", options = """{"refId": "T-A"}"""),
        )
        assertEquals(listOf(even), listOf(even).after(id = "joinByField", options = """{"byField": "time"}"""))
    }

    @Test
    fun `keeps the frames without the field for a later join`() {
        MODES.forEach { mode ->
            val first =
                star
                    .after(
                        id = "joinByField",
                        options = """{"byField": "GA", "mode": "$mode", "keepUnjoinedFrames": true}""",
                    )
            val second = first.after(id = "joinByField", options = """{"byField": "PA", "mode": "$mode"}""").single()

            assertEquals(listOf("GA", "PA", "Val", "GA_TEXT"), first.first().fields.map(Field::name))
            assertEquals("joinByField-A-B", first.first().refId)
            assertEquals(listOf(lookupPa), first.drop(1))
            val row =
                listOf(
                    texts("PA", "x"),
                    texts("GA", "a"),
                    numbers("Val", 1),
                    texts("GA_TEXT", "Alpha"),
                    texts("PA_TEXT", "Ex"),
                )
            assertEquals(row, second.fields)
        }
    }

    @Test
    fun `keeps frames only if the option and the field are set`() {
        val dropped = star.after(id = "joinByField", options = """{"byField": "GA"}""")
        val inferred = listOf(even, odd, fact).after(id = "joinByField", options = """{"keepUnjoinedFrames": true}""")

        assertEquals(listOf("GA", "PA", "Val", "GA_TEXT"), dropped.single().fields.map(Field::name))
        assertEquals(5, inferred.single().fields.size)
    }

    @Test
    fun `keeps the others if one frame or none has the field`() {
        val one =
            listOf(fact, lookupPa)
                .after(id = "joinByField", options = """{"byField": "GA", "keepUnjoinedFrames": true}""")
        val none = star.after(id = "joinByField", options = """{"byField": "other", "keepUnjoinedFrames": true}""")

        assertEquals(listOf(fact.copy(refId = "joinByField-A"), lookupPa), one)
        assertEquals(star, none)
    }

    private companion object {
        val MODES = listOf("outer", "outerTabular", "inner")
    }
}
