package org.dr460nf1r3.dragoneye.core.logs.logql

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SELECTOR = """{job="node"}"""

class QueryResultTest {
    @Test
    fun `a selector with its pipeline gives lines`() =
        assertResult(QueryResult.LINES, SELECTOR, """$SELECTOR |= "rate(" | json | level="error" # sum()""")

    @Test
    fun `a calculation gives numbers, also with a macro as its range`() =
        assertResult(
            QueryResult.NUMBERS,
            "sum by (job) (count_over_time($SELECTOR | json [5m]))",
            "rate($SELECTOR[\$__auto])",
            "rate($SELECTOR[\$__rate_interval]) / 2",
            "vector(1)",
        )

    @Test
    fun `nobody knows it for a text with an error`() =
        assertResult(QueryResult.UNKNOWN, "", " ", "{}", "{job=", "up", "rate($SELECTOR", "sum(rate($SELECTOR[5m])")

    /** Loki reads each of these without an error, and only a calculation has a function or a number at its start. */
    @Test
    fun `agrees with the trees of the original parser`() {
        val lines = checkNotNull(javaClass.getResource("/trees.txt")).readText().trim().lines()
        val valid = lines.map { it.split("\t") }.filter { (_, tree) -> "⚠" !in tree }

        val (forLines, others) = valid.partition { (_, tree) -> "2LogExpr" in tree }
        assertEquals(listOf(true, true), listOf(forLines, others).map { it.size > 30 })
        assertResult(QueryResult.LINES, *forLines.queries())
        assertResult(QueryResult.NUMBERS, *others.queries())
    }

    private fun List<List<String>>.queries() = map { (query, _) -> Json.decodeFromString<String>(query) }.toTypedArray()

    private fun assertResult(
        expected: QueryResult,
        vararg queries: String,
    ) = queries.forEach { assertEquals(it, expected, resultOf(it)) }
}
