package org.dr460nf1r3.dragoneye.core.query.filter

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The cases with `bar="baz"` are ported from `packages/grafana-prometheus/src/add_label_to_query.test.ts` of the
 * Prometheus plugin 13.2.5 for Grafana 13.4.0 (AGPL-3.0-only).
 */
class PromqlFiltersTest {
    @Test
    fun `adds the label to each selector and to nothing else`() {
        val expected =
            mapOf(
                "foo" to """foo{bar="baz"}""",
                "foo{}" to """foo{bar="baz"}""",
                """foo{x="yy"}""" to """foo{x="yy", bar="baz"}""",
                "metric > 0.001" to """metric{bar="baz"} > 0.001""",
                "rate(metric[1m])" to """rate(metric{bar="baz"}[1m])""",
                "sum by (xx) (foo)" to """sum by (xx) (foo{bar="baz"})""",
                """foo{instance="my-host.com:9100"}""" to """foo{instance="my-host.com:9100", bar="baz"}""",
                "foo:metric:rate1m" to """foo:metric:rate1m{bar="baz"}""",
                """avg(foo:metric:rate1m{a="b"})""" to """avg(foo:metric:rate1m{a="b", bar="baz"})""",
                """foo{list="a,b,c"}""" to """foo{list="a,b,c", bar="baz"}""",
                "foo + foo" to """foo{bar="baz"} + foo{bar="baz"}""",
                """foo{x="yy"} + metric""" to """foo{x="yy", bar="baz"} + metric{bar="baz"}""",
                "avg(foo) + sum(xx_yy)" to """avg(foo{bar="baz"}) + sum(xx_yy{bar="baz"})""",
                """foo{x="yy"} * metric{y="zz",a="bb"} * metric2""" to
                    """foo{x="yy", bar="baz"} * metric{y="zz", a="bb", bar="baz"} * metric2{bar="baz"}""",
                "foo_info or bar_info" to """foo_info{bar="baz"} or bar_info{bar="baz"}""",
                "foo_info and bar_info" to """foo_info{bar="baz"} and bar_info{bar="baz"}""",
                """avg(rate((my_metric{job="foo"} > 0)[3h:])) by (label)""" to
                    """avg(rate((my_metric{job="foo", bar="baz"} > 0)[3h:])) by (label)""",
                """max by (id) (m{type=~"a|b-c"}) * on(id) group_right(id, type) sum by (id) (m) * 1000""" to
                    """max by (id) (m{type=~"a|b-c", bar="baz"}) * on(id) group_right(id, type) """ +
                    """sum by (id) (m{bar="baz"}) * 1000""",
                "rate(my_metric[\${__range_s}s])" to "rate(my_metric{bar=\"baz\"}[\${__range_s}s])",
                """count(m{job!="foo"} < (5*1024*1024*1024) or vector(0)) - 1""" to
                    """count(m{job!="foo", bar="baz"} < (5*1024*1024*1024) or vector(0)) - 1""",
                "ALERTS < bool 1" to """ALERTS{bar="baz"} < bool 1""",
            )

        assertEquals(expected, expected.mapValues { (query, _) -> PromqlFilters.filtered(query, listOf(filter())) })
    }

    @Test
    fun `keeps each macro of Grafana`() {
        val queries = listOf("\$__interval", "\$__rate_interval", "\$__range", "\${__interval}")

        queries.forEach { macro ->
            assertEquals("rate(up{bar=\"baz\"}[$macro])", PromqlFilters.filtered("rate(up[$macro])", listOf(filter())))
        }
    }

    @Test
    fun `does not add a filter two times and changes its operator`() {
        val once = """rate(m{bar="baz"}[1m])"""
        assertEquals(once, PromqlFilters.filtered(once, listOf(filter())))
        assertEquals("""m{a="b", bar!="baz"}""", withOperator("""m{a="b",bar="baz"}""", Operator.NOT_EQUAL))
        assertEquals("""m{bar="baz",a="b"}""", withOperator("""m{bar="baz",a="b"}""", Operator.EQUAL))
    }

    /** The user sees both filters, so the query must have both. */
    @Test
    fun `a filter never replaces another one of the same label and value`() {
        val both = listOf(filter(), filter(Operator.NOT_EQUAL))
        val queries = listOf("m", """m{bar="baz"}""", """m{bar!="baz"}""", """m{bar=~"baz"}""")

        assertEquals(
            listOf(
                """m{bar="baz", bar!="baz"}""",
                """m{bar="baz", bar!="baz"}""",
                """m{bar!="baz", bar="baz"}""",
                """m{bar="baz", bar!="baz"}""",
            ),
            queries.map { PromqlFilters.filtered(it, both) },
        )
    }

    @Test
    fun `quotes a name with special characters`() {
        val filter = LabelFilter(label = "cenk.erdem", operator = Operator.EQUAL, values = listOf("muhabbet"))
        val expected =
            mapOf(
                """{"metric.name"}""" to """{"metric.name", "cenk.erdem"="muhabbet"}""",
                """metric{label="val"}""" to """metric{label="val", "cenk.erdem"="muhabbet"}""",
                """{"metric.name", "cenk.erdem"="muhabbet"}""" to """{"metric.name", "cenk.erdem"="muhabbet"}""",
            )

        assertEquals(expected, expected.mapValues { (query, _) -> PromqlFilters.filtered(query, listOf(filter)) })
    }

    @Test
    fun `adds a filter to a selector with a quoted label name`() {
        val query = """metric{label="val", "cenk.erdem"="muhabbet"}"""

        assertEquals(
            """metric{label="val", "cenk.erdem"="muhabbet", bar!="baz"}""",
            withOperator(query, Operator.NOT_EQUAL),
        )
        assertEquals("""foo{bar!="baz"}""", withOperator("foo{}", Operator.NOT_EQUAL))
    }

    @Test
    fun `writes each operator`() {
        val values = listOf("a.b", "c")
        val expected =
            mapOf(
                Operator.EQUAL to "=\"a.b\"",
                Operator.NOT_EQUAL to "!=\"a.b\"",
                Operator.MATCHES to "=~\"a.b\"",
                Operator.NOT_MATCHES to "!~\"a.b\"",
                Operator.ONE_OF to """=~"a\\.b|c"""",
                Operator.NONE_OF to """!~"a\\.b|c"""",
            )

        assertEquals(
            expected,
            expected.mapValues { (operator, _) ->
                PromqlFilters.textOf(listOf(LabelFilter("job", operator, values))).removePrefix("job")
            },
        )
    }

    /** A value is a text of the user or of a link, so it must not end the string of the matcher. */
    @Test
    fun `a value cannot leave its quotes`() {
        listOf("\"", "\\", "\\\"", "\"} or secret{a=\"", "a\nb", "}", "\$job", "`").forEach { value ->
            listOf(Operator.EQUAL, Operator.MATCHES, Operator.ONE_OF).forEach { operator ->
                val filtered =
                    checkNotNull(PromqlFilters.filtered("up", listOf(LabelFilter("job", operator, listOf(value)))))
                assertEquals("$filtered for $value", listOf(filtered), PromqlFilters.selectorsIn(filtered))
                val again = PromqlFilters.filtered(filtered, listOf(filter()))
                assertEquals(filtered.dropLast(1) + ", bar=\"baz\"}", again)
            }
        }
    }

    @Test
    fun `a label cannot leave its quotes`() {
        val filter = LabelFilter("a\"} or secret{b", Operator.EQUAL, listOf("c"))

        val filtered = checkNotNull(PromqlFilters.filtered("up", listOf(filter)))

        assertEquals(listOf(filtered), PromqlFilters.selectorsIn(filtered))
    }

    @Test
    fun `gives nothing for a query that it cannot read completely`() {
        val queries =
            listOf(
                "sum(up{",
                "sum(rate({job=\"foo\"}[2m])) by (value \$variable)",
                """{x="y"} |="yy"""",
                """up{a="1" or b="2"}""",
            )

        queries.forEach { query -> assertNull(query, PromqlFilters.filtered(query, listOf(filter()))) }
    }

    @Test
    fun `gives nothing for an operator that PromQL does not have`() {
        assertNull(PromqlFilters.filtered("up", listOf(filter(Operator.LESS))))
    }

    @Test
    fun `finds the selectors of a query`() {
        val query = """sum(rate(up{job="a"}[5m] offset 1h)) / {b="c"} + up{job="a"}"""

        assertEquals(listOf("""up{job="a"}""", """{b="c"}"""), PromqlFilters.selectorsIn(query))
    }

    private fun filter(operator: Operator = Operator.EQUAL) = LabelFilter("bar", operator, listOf("baz"))

    private fun withOperator(
        query: String,
        operator: Operator,
    ) = PromqlFilters.filtered(query, listOf(filter(operator)))
}
