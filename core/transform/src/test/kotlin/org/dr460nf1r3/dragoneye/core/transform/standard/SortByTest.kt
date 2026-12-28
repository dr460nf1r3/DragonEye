package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.raw
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from packages/grafana-data/src/transformations/transformers/sortBy.test.ts of Grafana 13.4.0 (Apache-2.0). */
class SortByTest {
    private val teams =
        frameOf(
            texts("team", "b", "a", "b", "a", "a"),
            numbers("score", 10, 10, 20, 20, 15),
            texts("name", "zoe", "bob", "cal", "amy", "ann"),
        )

    @Test
    fun `without a field that exists the frame stays as it is`() {
        listOf("[]", """[{"field": ""}, {"field": "other"}]""").forEach { sort ->
            assertEquals(listOf(teams), listOf(teams).after(id = "sortBy", options = """{"sort": $sort}"""))
        }
    }

    @Test
    fun `sorts all columns by the time in both directions`() {
        val frame = frameOf(times("time", 10, 9, 8), texts("text", "a", "z", "b"))
        val ascending = frameOf(times("time", 8, 9, 10), texts("text", "b", "z", "a"))

        assertEquals(
            listOf(ascending),
            listOf(frame).after(id = "sortBy", options = """{"sort": [{"field": "time"}]}"""),
        )
        assertEquals(
            listOf(frame),
            listOf(ascending).after(id = "sortBy", options = """{"sort": [{"field": "time", "desc": true}]}"""),
        )
    }

    @Test
    fun `a later field decides between equal rows`() {
        val cases =
            mapOf(
                """{"field": "team"}, {"field": "score", "desc": true}""" to listOf("amy", "ann", "bob", "cal", "zoe"),
                """{"field": "team", "desc": true}, {"field": "score"}""" to listOf("zoe", "cal", "bob", "ann", "amy"),
                """{"field": "team"}, {"field": "x"}, {"field": "score", "desc": true}""" to
                    listOf("amy", "ann", "bob", "cal", "zoe"),
                """{"field": ""}, {"field": "score", "desc": true}""" to listOf("cal", "amy", "ann", "zoe", "bob"),
                """{"index": 2}""" to listOf("amy", "ann", "bob", "cal", "zoe"),
            )

        cases.forEach { (sort, expected) ->
            assertEquals(
                sort,
                expected,
                listOf(teams)
                    .after(id = "sortBy", options = """{"sort": [$sort]}""")
                    .single()
                    .fields[2]
                    .column
                    .raw,
            )
        }
    }

    @Test
    fun `texts ignore case and accents and have the empty ones at the end`() {
        val names = texts("name", null, "b2", "b10", "Éa", "eb", "", "B1", "a_b", "a b", "a1").shownAs("Shown")

        val expected = listOf("a b", "a_b", "a1", "B1", "b10", "b2", "Éa", "eb", null, "")
        assertEquals(expected, sorted(names, isDescending = false))
        assertEquals(listOf(null, "") + expected.dropLast(2).reversed(), sorted(names, isDescending = true))
    }

    @Test
    fun `a missing number counts as zero and false is behind true`() {
        assertEquals(listOf(-1.0, null, 0.0, 2.0), sorted(numbers("Shown", 2, null, -1, 0), isDescending = false))
        assertEquals(listOf(true, false, null), sorted(flags("Shown", listOf(false, true, null)), isDescending = false))
        assertEquals(listOf(-5L, 3L, null), sorted(times("Shown", null, 3, -5), isDescending = false))
    }

    private fun sorted(
        field: Field,
        isDescending: Boolean,
    ): List<Any?> {
        val options = """{"sort": [{"field": "Shown", "desc": $isDescending}]}"""
        return listOf(frameOf(field))
            .after("sortBy", options)
            .single()
            .fields
            .single()
            .column
            .raw
    }
}
