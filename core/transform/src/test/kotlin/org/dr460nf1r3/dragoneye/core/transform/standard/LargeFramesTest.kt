package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

class LargeFramesTest {
    private val frame =
        frameOf(
            times("Time", *Array(ROWS) { it }),
            numbers("Value", *Array(ROWS) { it * 7_919L % ROWS }),
            texts("Text", *Array(ROWS) { "host-${it % 500}" }),
        )

    // A step whose time grows with the square of the rows would need minutes here.
    @Test(timeout = 30_000)
    fun `each step can change the largest frame`() {
        val twice = listOf(frame, frame)
        val same = List(2) { frameOf(texts("key", *Array(ROWS) { "same" }), numbers("n$it", *Array(ROWS) { 1 })) }
        val steps =
            listOf(
                listOf(frame) to listOf("sortBy", """{"sort": [{"field": "Text"}, {"field": "Value"}]}"""),
                listOf(frame) to listOf("limit", """{"limitField": 199999}"""),
                twice to listOf("merge", "{}"),
                same to listOf("merge", """{"refId": "same"}"""),
                twice to listOf("joinByField", """{"byField": "Value"}"""),
                twice to listOf("joinByField", """{"byField": "Value", "mode": "inner"}"""),
                listOf(frame) to listOf("seriesToRows", "{}"),
                twice to listOf("concatenate", "{}"),
                listOf(frame) to listOf("histogram", "{}"),
                listOf(frame) to listOf("filterByValue", FILTER),
                listOf(frame) to listOf("groupBy", """{"fields": {"Text": {"operation": "groupby"}, $SUM}}"""),
                listOf(frame) to listOf("groupBy", """{"fields": {"Time": {"operation": "groupby"}, $SUM}}"""),
            )

        steps.forEach { (frames, step) ->
            val (id, options) = step
            assertEquals(id, 1, frames.after(id = id, options = options).size)
        }
    }

    private companion object {
        const val ROWS = 200_000
        const val SUM = """"Value": {"operation": "aggregate", "aggregations": ["sum", "max"]}"""
        const val CONFIG = """{"id": "greater", "options": {"value": 9}}"""
        const val FILTER = """{"filters": [{"fieldName": "Value", "config": $CONFIG}]}"""
    }
}
