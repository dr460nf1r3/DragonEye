package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuilderQueryTest {
    private val app = matcher("app=frontend")

    /** Each text is also what the builder writes for the query. */
    @Test
    fun `the text and the builder have the same query`() {
        mapOf(
            "{}" to BuilderQuery(),
            """{app="frontend"}""" to BuilderQuery(listOf(app)),
            """{app="frontend", a!="1", b=~"2", c!~"3"}""" to
                BuilderQuery(
                    listOf(
                        app,
                        matcher("a!=1"),
                        matcher("b=~2"),
                        matcher("c!~3"),
                    ),
                ),
            """{app="frontend"} |= "a" != "b" |~ "c" !~ "d"""" to
                BuilderQuery(
                    listOf(app),
                    listOf(
                        LineFilter("a"),
                        LineFilter("b", LineFilter.Operation.CONTAINS_NOT),
                        LineFilter("c", LineFilter.Operation.MATCHES),
                        LineFilter("d", LineFilter.Operation.MATCHES_NOT),
                    ),
                ),
            """{app="frontend"} |= "a" | level="error" | trace!="1"""" to
                BuilderQuery(
                    listOf(app),
                    listOf(LineFilter("a")),
                    listOf(matcher("level=error"), matcher("trace!=1")),
                ),
            """{} |= "a" | level="error"""" to
                BuilderQuery(emptyList(), listOf(LineFilter("a")), listOf(matcher("level=error"))),
        ).forEach { (text, query) ->
            assertEquals(query, text.toBuilderQuery())
            assertEquals(text, query.toString())
        }
    }

    @Test
    fun `each character of a value stays`() {
        val value =
            """
            a"b\c
            d`e ä€😀 {x="y"} | # \n
            """.trimIndent()
        val matcher = LabelMatcher(name = "a", value = value)
        val query = BuilderQuery(listOf(matcher), listOf(LineFilter(value)), listOf(matcher))

        assertEquals(query, query.toString().toBuilderQuery())
    }

    @Test
    fun `reads other notations of the same query`() {
        val lineFilters = listOf(LineFilter("""\d"""), LineFilter("b"))
        val expected = BuilderQuery(listOf(app), lineFilters, listOf(matcher("c=d")))
        val text =
            """
            { app = `frontend` }|=`\d`
              | c = "d"
              |= "b"
            """.trimIndent()

        assertEquals(expected, text.toBuilderQuery())
        assertEquals(BuilderQuery(), "  ".toBuilderQuery())
    }

    /** The user would lose a part of the query. */
    @Test
    fun `the builder does not take a query that it cannot show`() {
        listOf(
            """{app="frontend"} | json""",
            """{app="frontend"} | logfmt | level="error"""",
            """{app="frontend"} | line_format "x"""",
            """{app="frontend"} |= "a" or "b"""",
            """{app="frontend"} |> "<_> a"""",
            """{app="frontend"} |= ip("10.0.0.0/8")""",
            """{app="frontend"} | a > 5""",
            """{app="frontend"} | a = 5s""",
            """{app="frontend"} | a = ip("10.0.0.0/8")""",
            """{app="frontend"} | a="b" or c="d"""",
            """{app="frontend"} | a="b", c="d"""",
            """{app="frontend"} # a comment""",
            """rate({app="frontend"}[5m])""",
            """{app="frontend"} or {app="backend"}""",
        ).forEach { assertNull(it, it.toBuilderQuery()) }
    }

    @Test
    fun `the builder does not take a query with an error`() {
        listOf(
            """{app="frontend"""",
            """{app=}""",
            """{app="frontend",}""",
            """{a="\q"}""",
            """{a="b"} |= "\q"""",
            "app",
        ).forEach { assertNull(it, it.toBuilderQuery()) }
    }

    /**
     * Ported from the test `TestParseLogSelectorExpr_equalityMatcher` in `pkg/logql/syntax/parser_test.go` of Loki
     * 3.7.11 (AGPL-3.0-only).
     */
    @Test
    fun `a selector needs a matcher that does not accept an empty value`() {
        mapOf(
            """{foo="bar"}""" to true,
            """{foo!="bar"}""" to false,
            """{app="baz", foo!="bar"}""" to true,
            """{app=~".+"}""" to true,
            """{app=~".*"}""" to false,
            """{foo=~"bar|baz"}""" to true,
            """{foo!~"bar|baz"}""" to false,
        ).forEach { (text, isRunnable) -> assertEquals(text, isRunnable, text.toBuilderQuery()?.isRunnable) }
    }

    @Test
    fun `a query with a wrong part cannot run`() {
        val runnable = BuilderQuery(listOf(app))
        val queries =
            listOf(
                BuilderQuery(),
                BuilderQuery(listOf(matcher("app="))),
                BuilderQuery(listOf(app, LabelMatcher(name = "a", value = "(", operation = Operation.NOT_MATCHES))),
                BuilderQuery(listOf(app, matcher("my-label=a"))),
                runnable.copy(lineFilters = listOf(LineFilter("(", LineFilter.Operation.MATCHES))),
                runnable.copy(labelFilters = listOf(LabelMatcher(name = "", value = "a"))),
            )

        assertEquals(emptyList<BuilderQuery>(), queries.filter { it.isRunnable })
        assertEquals(true, runnable.copy(lineFilters = listOf(LineFilter("("))).isRunnable)
    }

    /** The user copies such a text from a line with JSON. The regular expressions of Android refuse it. */
    @Test
    fun `a brace in a line filter needs no backslash, as in Loki`() {
        val valid =
            listOf("{", "}", """{"level":"error"}""", "a{1,", """\{""").map {
                LineFilter(it, LineFilter.Operation.MATCHES)
            }
        val refused = listOf("(", "[", "a{2,1}", "*").map { LineFilter(it, LineFilter.Operation.MATCHES) }

        assertEquals(emptyList<LineFilter>(), valid.filterNot { it.isValid })
        assertEquals(emptyList<LineFilter>(), refused.filter { it.isValid })
    }

    private fun matcher(text: String) = checkNotNull(text.toLabelMatcher())
}
