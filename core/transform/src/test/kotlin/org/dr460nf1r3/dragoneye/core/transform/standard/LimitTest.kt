package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from packages/grafana-data/src/transformations/transformers/limit.test.ts of Grafana 13.4.0 (Apache-2.0). */
class LimitTest {
    private val frame =
        frameOf(
            times("time", 3000, 4000, 5000, 6000, 7000, 8000),
            texts("message", "one", "two", "two", "three", "three", "three"),
            numbers("values", 1, 2, 2, 3, 3, 3),
        )
    private val first =
        frameOf(times("time", 3000, 4000, 5000), texts("message", "one", "two", "two"), numbers("values", 1, 2, 2))
    private val last =
        frameOf(
            times("time", 6000, 7000, 8000),
            texts("message", "three", "three", "three"),
            numbers("values", 3, 3, 3),
        )

    @Test
    fun `keeps the first or the last rows`() {
        val cases = mapOf("3" to first, "\"3\"" to first, "-3" to last, "\"-3\"" to last)

        cases.forEach { (limit, expected) ->
            assertEquals(
                limit,
                listOf(expected),
                listOf(frame).after(id = "limit", options = """{"limitField": $limit}"""),
            )
        }
    }

    @Test
    fun `keeps all rows of a shorter frame and with a limit that is no number`() {
        listOf("7", "6", "-9", "\"\"", "\"many\"").forEach { limit ->
            assertEquals(
                limit,
                listOf(frame),
                listOf(frame).after(id = "limit", options = """{"limitField": $limit}"""),
            )
        }
    }

    @Test
    fun `the default is ten rows and zero gives none`() {
        val long = frameOf(numbers("n", *Array(12) { it }))

        assertEquals(listOf(frameOf(numbers("n", *Array(10) { it }))), listOf(long).after("limit"))
        assertEquals(listOf(frameOf(numbers("n"))), listOf(long).after(id = "limit", options = """{"limitField": 0}"""))
    }
}
