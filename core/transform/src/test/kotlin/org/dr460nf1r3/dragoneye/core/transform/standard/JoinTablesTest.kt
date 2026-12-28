package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.TooManyRowsProblem
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class JoinTablesTest {
    private val byKey: FieldTest = { field, _ -> field.name == "key" }
    private val tables =
        listOf(
            frameOf(texts("key", "A", "A", "B", "C"), numbers("l", 1, 2, 3, 4)),
            frameOf(texts("key", "A", "B", "B", "D"), numbers("m", 10, 20, 30, 40)),
            frameOf(texts("key", "A", "B", "E"), numbers("r", 100, 200, 300)),
        )
    private val measurements = frameOf(texts("key", "a", "b"), numbers("Val", 1, 2))
    private val lookup = frameOf(texts("key", "a", "b"), texts("text", "Alpha", "Beta"))
    private val otherLookup = frameOf(texts("PA", "x", "y"), texts("PA_TEXT", "Ex", "Why"))

    @Test
    fun `duplicate keys give a row for each pair`() {
        val people =
            frameOf(
                texts("key", "NON-BINARY", "MALE", "MALE", "FEMALE", "FEMALE", "NON-BINARY", "COW"),
                numbers("count", 18, 72, 13, 17, 71, 7, 1),
            )
        val totals = frameOf(texts("key", "MALE", "NON-BINARY", "FEMALE", "DOG"), numbers("count", 103, 95, 201, 6))

        val inner =
            listOf(
                texts("key", "NON-BINARY", "MALE", "MALE", "FEMALE", "FEMALE", "NON-BINARY"),
                numbers("count", 18, 72, 13, 17, 71, 7),
                numbers("count", 95, 103, 103, 201, 201, 95),
            )
        val outer =
            listOf(
                texts("key", "NON-BINARY", "MALE", "MALE", "FEMALE", "FEMALE", "NON-BINARY", "COW", "DOG"),
                numbers("count", 18, 72, 13, 17, 71, 7, 1, null),
                numbers("count", 95, 103, 103, 201, 201, 95, null, 6),
            )
        assertEquals(inner, join(JoinMode.INNER, people, totals).fields)
        assertEquals(outer, join(JoinMode.OUTER_TABULAR, people, totals).fields)
    }

    @Test
    fun `joins three tables`() {
        val outer =
            listOf(
                texts("key", "A", "A", "B", "B", "C", "D", "E"),
                numbers("l", 1, 2, 3, 3, 4, null, null),
                numbers("m", 10, 10, 20, 30, null, 40, null),
                numbers("r", 100, 100, 200, 200, null, null, 300),
            )
        val inner =
            listOf(
                texts("key", "A", "A", "B", "B"),
                numbers("l", 1, 2, 3, 3),
                numbers("m", 10, 10, 20, 30),
                numbers("r", 100, 100, 200, 200),
            )

        assertEquals(outer, joinFrames(tables, byKey, mode = JoinMode.OUTER_TABULAR)?.fields)
        assertEquals(inner, joinFrames(tables, byKey, mode = JoinMode.INNER)?.fields)
    }

    @Test
    fun `a missing key has no partner`() {
        val left = frameOf(texts("key", "A", null, "B"), numbers("l", 1, 2, 3))
        val right = frameOf(texts("key", "A", "B", null), numbers("r", 10, 20, 30))

        val outer =
            listOf(texts("key", "A", "B", null, null), numbers("l", 1, 3, 2, null), numbers("r", 10, 20, null, 30))
        val inner = listOf(texts("key", "A", "B"), numbers("l", 1, 3), numbers("r", 10, 20))
        assertEquals(outer, join(JoinMode.OUTER_TABULAR, left, right).fields)
        assertEquals(inner, join(JoinMode.INNER, left, right).fields)
    }

    @Test
    fun `a text finds the number that it shows`() {
        val left = frameOf(texts("key", "2", "x"), numbers("l", 1, 2))
        val right = frameOf(numbers("key", 1.5, 2), numbers("r", 10, 20))

        assertEquals(
            listOf(texts("key", "2"), numbers("l", 1), numbers("r", 20)),
            join(JoinMode.INNER, left, right).fields,
        )
    }

    @Test
    fun `an outer table join by a number repeats the second table as upstream does`() {
        val left = frameOf(numbers("key", 2), numbers("l", 1))
        val right = frameOf(numbers("key", 7, 2), numbers("r", 70, 20))

        val expected = listOf(numbers("key", 2, 2, 7), numbers("l", 1, null, null), numbers("r", 20, 20, 70))
        assertEquals(expected, join(JoinMode.OUTER_TABULAR, left, right).fields)
    }

    @Test
    fun `an inner join with empty tables keeps the fields`() {
        val expected = listOf(texts("key"), texts("B"), texts("C"))

        assertEquals(
            expected,
            join(JoinMode.INNER, frameOf(texts("key"), texts("B")), frameOf(texts("key"), texts("C"))).fields,
        )
    }

    @Test
    fun `an inner join has no rows if a frame does not have the key`() {
        val empty = frameOf(times("Time"), numbers("Value"))
        val all = listOf(texts("key"), numbers("Val"), texts("text"))
        val cases =
            mapOf(
                listOf(measurements, lookup, otherLookup) to all,
                listOf(measurements, empty, lookup) to all,
                listOf(otherLookup, lookup) to listOf(texts("key"), texts("text")),
                listOf(frameOf(), lookup) to listOf(texts("key"), texts("text")),
                listOf(otherLookup) to emptyList(),
            )

        cases.forEach { (frames, expected) ->
            assertEquals(expected, joinFrames(frames, byKey, mode = JoinMode.INNER)?.fields)
        }
    }

    @Test
    fun `an outer join leaves out a frame without the key but not a single one`() {
        val expected = listOf(texts("key", "a", "b"), numbers("Val", 1, 2), texts("text", "Alpha", "Beta"))

        listOf(JoinMode.OUTER, JoinMode.OUTER_TABULAR).forEach { mode ->
            assertEquals(expected, join(mode, measurements, lookup, otherLookup).fields)
            assertEquals(otherLookup, join(mode, otherLookup))
        }
    }

    @Test
    fun `stops before a join that is too large`() {
        val size = 1_000
        val left = frameOf(texts("key", *Array(size) { "same" }), numbers("l", *Array(size) { it }))
        val series =
            List(size) { frameOf(times("Time", *Array(10) { row -> it * 10 + row }), numbers("v", *Array(10) { 1 })) }

        val problem = runCatching { join(JoinMode.INNER, left, left) }.exceptionOrNull()
        assertEquals(TooManyRowsProblem::class, problem?.run { this::class })
        val cells = runCatching { joinFrames(series) }.exceptionOrNull()
        assertEquals("The result has more than 5000000 cells.", (cells as? TransformationProblem)?.message)
    }

    private fun join(
        mode: JoinMode,
        vararg frames: Frame,
    ): Frame = joinFrames(frames.toList(), byKey, mode = mode) ?: throw AssertionError("no frame")
}
