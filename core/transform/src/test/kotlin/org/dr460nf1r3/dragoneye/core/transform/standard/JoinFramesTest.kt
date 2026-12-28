package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class JoinFramesTest {
    private val first = frameOf(times("TheTime", 1000, 2000), numbers("A", 1, 100))
    private val second =
        frameOf(
            times("_time", 1000, 1500, 2000),
            numbers("A", 2, 20, 200),
            numbers("B", 3, 30, 300),
            texts("C", "first", "second", "third"),
        )

    @Test
    fun `an outer join by time has all times`() {
        val expected =
            listOf(
                times("TheTime", 1000, 1500, 2000),
                numbers("A", 1, null, 100),
                numbers("A", 2, 20, 200),
                numbers("B", 3, 30, 300),
                texts("C", "first", "second", "third"),
            )

        assertEquals(expected, joinFrames(listOf(first, second))?.fields)
    }

    @Test
    fun `an inner join by time has only the times of both frames`() {
        val expected =
            listOf(
                times("TheTime", 1000, 2000),
                numbers("A", 1, 100),
                numbers("A", 2, 200),
                numbers("B", 3, 300),
                texts("C", "first", "third"),
            )

        assertEquals(expected, joinFrames(listOf(first, second), mode = JoinMode.INNER)?.fields)
    }

    @Test
    fun `leaves out the fields that are not kept and never the key`() {
        val isKept: FieldTest = { field, _ -> field.name == "B" }

        val expected = listOf(times("TheTime", 1000, 1500, 2000), numbers("B", 3, 30, 300))
        assertEquals(expected, joinFrames(listOf(first, second), isKept = isKept)?.run { fields })
        assertEquals(listOf("_time", "B"), joinFrames(listOf(second), isKept = isKept)?.run { fields.map(Field::name) })
    }

    @Test
    fun `the first number joins a single frame without a time`() {
        val frame = frameOf(texts("name", "a", "b", "c"), numbers("A", 3, 1, 2))

        assertEquals(frameOf(texts("name", "b", "c", "a"), numbers("A", 1, 2, 3)), joinFrames(listOf(frame)))
        assertEquals(emptyList<Field>(), joinFrames(listOf(frame, frame))?.fields)
        assertEquals(null, joinFrames(emptyList()))
    }

    @Test
    fun `sorts the frames by the key`() {
        val unsorted = frameOf(times("TheTime", 1000, 2000, 1500), numbers("A1", 1, 2, 15))
        val reversed = frameOf(times("Time", 2000, 1000), numbers("A2", 2, 1))

        val expected = listOf(times("TheTime", 1000, 1500, 2000), numbers("A1", 1, 15, 2), numbers("A2", 1, null, 2))
        assertEquals(expected, joinFrames(listOf(unsorted, reversed))?.fields)
        assertEquals(expected.take(2), joinFrames(listOf(unsorted))?.fields)
    }

    @Test
    fun `sorts frames with the same unsorted keys`() {
        val left = frameOf(times("Time", 3, 1, 2), numbers("A", 30, 10, 20))
        val right = frameOf(times("Time", 3, 1, 2), numbers("B", 33, 11, 22))

        val expected = listOf(times("Time", 1, 2, 3), numbers("A", 10, 20, 30), numbers("B", 11, 22, 33))
        assertEquals(expected, joinFrames(listOf(left, right))?.fields)
    }

    @Test
    fun `a value gets the name of its frame`() {
        val long = frameOf(times("Time", 1000, 2000), numbers("Value", 1, 100), name = "Muta")
        val short = frameOf(times("Time", 1000), numbers("Value", 150), name = "Muta")

        val joined = joinFrames(listOf(long, short)) ?: throw AssertionError("no frame")
        assertEquals(listOf("Time", "Muta", "Muta"), joined.fields.map(Field::name))
        assertEquals(listOf("Time", "Muta 1", "Muta 2"), joined.fields.map { sourceName(it, joined, listOf(joined)) })
    }

    @Test
    fun `the name of a frame becomes a label unless there is one`() {
        val named = numbers("Metric 1", 1, 100).labeled("name" to "bar")
        val frames =
            listOf(
                frameOf(times("Time", 1000, 2000), named, name = "Frame A"),
                frameOf(times("Time", 1000), numbers("Metric 2", 150), name = "Frame B"),
                frameOf(times("Time", 1000), numbers("Value", 150), name = "Frame C"),
            )

        val labels = joinFrames(frames)?.run { fields.map(Field::labels) }
        assertEquals(listOf(emptyMap(), mapOf("name" to "bar"), mapOf("name" to "Frame B"), emptyMap()), labels)
    }

    @Test
    fun `the last value of a duplicate time wins`() {
        val duplicates = frameOf(times("Time", 1000, 1000, 1000), numbers("A", 2, 20, 200))

        val expected = listOf(times("TheTime", 1000, 2000), numbers("A", 1, 100), numbers("A", 200, null))
        assertEquals(expected, joinFrames(listOf(first, duplicates))?.fields)
    }

    @Test
    fun `no frame with the key gives an empty frame`() {
        JoinMode.entries.forEach { mode ->
            assertEquals(
                mode.name,
                Frame("", null, emptyList()),
                joinFrames(listOf(first, second), byName("other"), mode = mode),
            )
        }
    }

    @Test
    fun `keys of texts stay in their order and other flags and numbers keep their type`() {
        val left = frameOf(texts("key", "b", "a"), flags("on", listOf(true, false)))
        val right = frameOf(texts("key", "c", "a"), numbers("n", 3, 1))

        val expected =
            listOf(texts("key", "b", "a", "c"), flags("on", listOf(true, false, null)), numbers("n", null, 1, 3))
        assertEquals(expected, joinFrames(listOf(left, right), byName("key"))?.fields)
    }

    @Test
    fun `finds an order that is probably ascending`() {
        val ascending =
            listOf(
                listOf(1, 2, 3, 4, 5),
                listOf(null, 2, 3, 4, null),
                listOf(null, null, 4, null),
                listOf(4),
                emptyList(),
            )
        val others = listOf(listOf(null, null, 5, 4, null), listOf(7, 6, null), listOf(7, 8, 6), listOf(1, 1))
        val gaps = listOf(listOf(null, null, 1), listOf(1, null, null), listOf(null, null, null), listOf(null, 1, null))
        val sampled = listOf(10, 20, 30, 5, 15, 7, 43, 29, 11)

        ascending.forEach { assertEquals("$it", true, isLikelyAscending(it.map { n -> n?.toDouble() })) }
        others.forEach { assertEquals("$it", false, isLikelyAscending(it.map { n -> n?.toDouble() })) }
        gaps.forEach { assertEquals("$it", true, isLikelyAscending(it.map { n -> n?.toDouble() }, samples = 3)) }
        assertEquals(false, isLikelyAscending(sampled.map(Int::toDouble), samples = 3))
    }

    private fun byName(name: String): FieldTest = { field, _ -> field.name == name }
}
