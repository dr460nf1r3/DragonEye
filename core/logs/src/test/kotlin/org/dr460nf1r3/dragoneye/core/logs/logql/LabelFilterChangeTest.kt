package org.dr460nf1r3.dragoneye.core.logs.logql

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val LABEL = "job"

/**
 * Ported from the tests of `toggleQueryFilter` in `src/datasource.test.ts` and from `src/modifyQuery.test.ts` of the
 * Loki plugin 13.2.5 of Grafana (AGPL-3.0-only). Our filters always have double quotes, and the space after an empty
 * selector stays.
 */
class LabelFilterChangeTest {
    @Test
    fun `filter for adds a filter to the selector and keeps the rest of the text`() {
        assertChanges(
            ::inSelector,
            """{bar="baz"}""" to """{bar="baz", job="grafana"}""",
            "{}" to """{job="grafana"}""",
            """{} | logfmt""" to """{job="grafana"} | logfmt""",
            """{x="y"} |="yy" !~"xx"""" to """{x="y", job="grafana"} |="yy" !~"xx"""",
            """{x=`y`, z!=`a`} | logfmt | c!=`d` """ to """{x="y", z!="a", job="grafana"} | logfmt | c!=`d` """,
            """{list="a,b,c"}""" to """{list="a,b,c", job="grafana"}""",
        )
    }

    @Test
    fun `filter for adds a filter to the pipeline behind the labels that it needs`() {
        assertChanges(
            ::inPipeline,
            """{a="b"}""" to """{a="b"} | job="grafana"""",
            """{a="b"} | logfmt | json""" to """{a="b"} | logfmt | json | job="grafana"""",
            """{a="b"} | logfmt | x="y"""" to """{a="b"} | logfmt | x="y" | job="grafana"""",
            """{a="b"} | logfmt | label_format c="d"""" to """{a="b"} | logfmt | label_format c="d" | job="grafana"""",
            """{a="b"} | logfmt | line_format "x"""" to """{a="b"} | logfmt | job="grafana" | line_format "x"""",
        )
    }

    @Test
    fun `filter for removes the filter that is already there`() {
        assertChanges(
            ::inPipeline,
            """{job="grafana"}""" to "{}",
            """{job="grafana", foo="bar"}""" to """{foo="bar"}""",
            """{foo="bar", job="grafana"}""" to """{foo="bar"}""",
            """{foo="bar"} | logfmt | job=`grafana`""" to """{foo="bar"} | logfmt""",
            """{foo="bar"} | json | job="grafana" | x="y"""" to """{foo="bar"} | json | x="y"""",
            """{job="grafana", job=~"g.*"} | job="grafana" | job="grafana"""" to """{job=~"g.*"}""",
        )
    }

    @Test
    fun `filter out replaces the opposite filter`() {
        assertChanges(
            ::outOfPipeline,
            """{bar="baz"} | logfmt""" to """{bar="baz"} | logfmt | job!="grafana"""",
            """{bar="baz"} | logfmt | job="grafana"""" to """{bar="baz"} | logfmt | job!="grafana"""",
            """{bar="baz"} | job!="grafana"""" to """{bar="baz"} | job!="grafana"""",
        )
        assertEquals(
            """{bar="baz", job!="grafana"}""",
            filterOut(
                query = """{bar="baz", job="grafana"}""",
                label = LABEL,
                value = "grafana",
                place = FilterPlace.SELECTOR,
            ),
        )
    }

    @Test
    fun `the value has its escapes in the query`() {
        val value = """"grafana/data"\"""
        val query = """{place="luna", job="\"grafana/data\"\\"}"""

        assertEquals(query, inSelector("""{place="luna"}""", value = value))
        assertEquals("""{place="luna"}""", inSelector(query, value = value))
    }

    /** The next stage would be a part of the comment. */
    @Test
    fun `a comment before the filter keeps its line`() {
        val query =
            """
            {foo="bar"} # a comment
            | job="grafana" | json
            """.trimIndent()

        assertEquals(query.replace(oldValue = """| job="grafana"""", newValue = ""), inPipeline(query))
    }

    @Test
    fun `a filter that is only a part of a condition does not count`() {
        val query = """{foo="bar"} | job="grafana" or x="y""""

        assertEquals("""$query | job="grafana"""", inPipeline(query))
    }

    @Test
    fun `a query with an error does not change`() {
        listOf("", "{foo=", """{foo="bar"} |""", """{foo="\q"}""", """{a="b"} or {c="d"}""")
            .forEach { assertNull(it, inSelector(it)) }
    }

    private fun assertChanges(
        change: (String) -> String?,
        vararg texts: Pair<String, String>,
    ) {
        assertEquals(texts.map { it.second }, texts.map { change(it.first) })
    }

    private fun inSelector(query: String) = inSelector(query, value = "grafana")

    private fun inSelector(
        query: String,
        value: String,
    ) = filterFor(query = query, label = LABEL, value = value, place = FilterPlace.SELECTOR)

    private fun inPipeline(query: String) =
        filterFor(query = query, label = LABEL, value = "grafana", place = FilterPlace.PIPELINE)

    private fun outOfPipeline(query: String) =
        filterOut(query = query, label = LABEL, value = "grafana", place = FilterPlace.PIPELINE)
}
