package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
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
 * Two series with their own names and labels.
 * Ported from packages/grafana-data/src/transformations/transformers/reduce.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ReduceTest {
    private val seriesA =
        frameOf(
            times("time", 3000, 4000, 5000, 6000),
            numbers("temperature", 3, 4, 5, 6),
            numbers("humidity", 10_000.3, 10_000.4, 10_000.5, 10_000.6),
            name = "A",
            refId = "B",
        )
    private val seriesB =
        frameOf(
            times("time", 1000, 3000, 5000, 7000),
            numbers("temperature", 1, 3, 5, 7),
            numbers("humidity", 11_000.1, 11_000.3, 11_000.5, 11_000.7),
            name = "B",
            refId = "E",
        )
    private val single = listOf(frameOf(times("time", 3000, 6000), numbers("temperature", 3, 6), refId = "A"))

    @Test
    fun `each series becomes a row with its calculations`() {
        val options = """{"reducers": ["first", "min", "max", "last", "uniqueValues", "count"]}"""
        val rows = listOf(seriesA, seriesB).after("reduce", options = options)

        val expected =
            frameOf(
                texts("Field", "A temperature", "A humidity", "B temperature", "B humidity"),
                numbers("First", 3, 10_000.3, 1, 11_000.1),
                numbers("Min", 3, 10_000.3, 1, 11_000.1),
                numbers("Max", 6, 10_000.6, 7, 11_000.7),
                numbers("Last", 6, 10_000.6, 7, 11_000.7),
                texts(
                    "All unique values",
                    "3, 4, 5, 6",
                    "10000.3, 10000.4, 10000.5, 10000.6",
                    "1, 3, 5, 7",
                    "11000.1, 11000.3, 11000.5, 11000.7",
                ),
                numbers("Count", 4, 4, 4, 4),
                refId = "reduce-B-E",
            )
        assertEquals(listOf(expected), rows)
    }

    @Test
    fun `the row has the name of its field in the panel`() {
        val frames = listOf("a", "2021").map { frameOf(times("Time", 3000), numbers("Value", 6), name = it) }
        val fields = listOf("a", "2021").map { frameOf(times("time", 3000), numbers(it, 6)) }

        listOf(frames, fields).forEach { data ->
            val expected = frameOf(texts("Field", "a", "2021"), numbers("Max", 6, 6), refId = "reduce-A-A")
            assertEquals(listOf(expected), data.after("reduce"))
        }
        assertEquals(
            texts("Field", "temperature", "humidity"),
            listOf(seriesA)
                .after("reduce")
                .single()
                .fields
                .first(),
        )
    }

    @Test
    fun `a series without values keeps its row`() {
        val empty = frameOf(times("time", 3000), numbers("temperature", null), name = "C", refId = "C")
        val options = """{"reducers": ["first", "max"]}"""

        val expected =
            frameOf(
                texts("Field", "C temperature", "A temperature", "A humidity"),
                numbers("First", Double.NaN, 3, 10_000.3),
                numbers("Max", Double.NaN, 6, 10_000.6),
                refId = "reduce-C-B",
            )
        assertEquals(listOf(expected), listOf(empty, seriesA).after("reduce", options = options))
        assertEquals(emptyList<Frame>(), emptyList<Frame>().after("reduce", options = options))
    }

    @Test
    fun `the labels can become fields`() {
        val frames =
            listOf(
                frameOf(
                    times("time", 3000),
                    numbers("value", 6).labeled("state" to "CA"),
                    numbers("value", 6).labeled("state" to "NY"),
                ),
                frameOf(
                    times("time", 3000),
                    numbers("value", 6).labeled("state" to "CA", "country" to "USA"),
                    numbers("value", 6).labeled("country" to "USA"),
                ),
            )

        val expected =
            frameOf(
                texts("Field", "value", "value", "value", "value"),
                texts("state", "CA", "NY", "CA", null),
                texts("country", null, null, "USA", "USA"),
                numbers("Max", 6, 6, 6, 6),
                refId = "reduce-A-A",
            )
        assertEquals(
            listOf(expected),
            frames.after("reduce", options = """{"reducers": ["max"], "labelsToFields": true}"""),
        )
    }

    @Test
    fun `a calculation of texts, times and yes or no keeps its values`() {
        val frame = frameOf(texts("host", "web", "db"), flags("up", listOf(true, false)), texts("port", "80", "443"))
        val options = """{"reducers": ["last", "allIsNull"]}"""

        assertEquals(
            listOf(texts("Field", "host", "up", "port"), texts("Last", "db", "false", "443")),
            listOf(frame)
                .after("reduce", options = options)
                .single()
                .fields
                .take(2),
        )
        assertEquals(
            flags("All Nulls", listOf(false, false, false)),
            listOf(frame)
                .after("reduce", options = options)
                .single()
                .fields
                .last(),
        )
        val port = """{"reducers": ["last"], "fields": {"id": "byName", "options": "port"}}"""
        assertEquals(
            numbers("Last", 443),
            listOf(frame)
                .after("reduce", options = port)
                .single()
                .fields
                .last(),
        )
        val time = """{"reducers": ["last"], "fields": {"id": "time"}}"""
        assertEquals(
            numbers("Last", 6000),
            single
                .after("reduce", options = time)
                .single()
                .fields
                .last(),
        )
    }

    @Test
    fun `the fields can keep their frame with one row`() {
        val options = """{"mode": "reduceFields", "reducers": ["last"]}"""

        val expected =
            listOf(
                frameOf(numbers("temperature", 6), refId = "A"),
                seriesA.copy(fields = listOf(numbers("temperature", 6), numbers("humidity", 10_000.6))),
            )
        assertEquals(expected, (single + seriesA).after("reduce", options = options))
        val withTime = """{"mode": "reduceFields", "reducers": ["last"], "includeTimeField": true, "refId": "T"}"""
        assertEquals(
            listOf(frameOf(times("time", 6000), numbers("temperature", 6), refId = "A")),
            single.after("reduce", options = withTime),
        )
    }

    @Test
    fun `several calculations of a field differ in a label`() {
        val apple = listOf(frameOf(numbers("value", 3, 4, 5).labeled("category" to "apple")))
        val options = """{"mode": "reduceFields", "reducers": ["max", "count", "allValues"]}"""

        val expected =
            frameOf(
                numbers("value", 5).labeled("category" to "apple", "reducer" to "Max"),
                numbers("value", 3).labeled("category" to "apple", "reducer" to "Count"),
                texts("value", "3, 4, 5").labeled("category" to "apple", "reducer" to "All values"),
            )
        assertEquals(listOf(expected), apple.after("reduce", options = options))
    }

    @Test
    fun `the user can name the result`() {
        assertEquals("T-A", single.after("reduce", options = """{"refId": "T-A"}""").single().refId)
        assertEquals(listOf(single.single().copy(refId = "T-A")), single.after("reduce", options = NOTHING))
        assertEquals(listOf(seriesA, seriesB), listOf(seriesA, seriesB).after("reduce", options = NOTHING))
    }

    private companion object {
        const val NOTHING = """{"reducers": [], "refId": "T-A"}"""
    }
}
