package org.dr460nf1r3.dragoneye.core.logs.logql

import org.junit.Assert.assertEquals
import org.junit.Test

class QueryResultTest {
    @Test
    fun `tells lines and numbers apart, and a text with an error is unknown`() {
        val expected =
            mapOf(
                """{job="node"}""" to QueryResult.LINES,
                """({job="node"} |= "a" | json)""" to QueryResult.LINES,
                """rate({job="node"}[5m])""" to QueryResult.NUMBERS,
                """sum by (job) (count_over_time({job="node"} | json [5m])) > 2""" to QueryResult.NUMBERS,
                "1 + 1" to QueryResult.NUMBERS,
                "" to QueryResult.UNKNOWN,
                "{job=" to QueryResult.UNKNOWN,
                """rate({job="node"}[5m]""" to QueryResult.UNKNOWN,
            )

        assertEquals(expected, expected.mapValues { (query) -> resultOf(query) })
    }
}
