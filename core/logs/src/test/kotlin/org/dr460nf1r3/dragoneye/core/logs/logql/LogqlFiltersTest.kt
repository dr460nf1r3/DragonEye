package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val JOB = LabelMatcher(name = "job", value = "grafana")

/**
 * Ported from the tests of `addLabelToQuery` in `src/modifyQuery.test.ts` and of `addAdHocFilters` in
 * `src/datasource.test.ts` of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only). Our filters always have double quotes,
 * the space after an empty selector stays, and a selector that does not change keeps its text.
 */
class LogqlFiltersTest {
    @Test
    fun `adds the filter to each selector and keeps the rest of the text`() {
        assertFiltered(
            """{x="yy"}""" to """{x="yy", job="grafana"}""",
            "{}" to """{job="grafana"}""",
            "rate({}[1m])" to """rate({job="grafana"}[1m])""",
            "sum by (host) (rate({} [1m]))" to """sum by (host) (rate({job="grafana"} [1m]))""",
            """{list="a,b,c"}""" to """{list="a,b,c", job="grafana"}""",
            "rate({}[5m]) + rate({}[5m])" to """rate({job="grafana"}[5m]) + rate({job="grafana"}[5m])""",
            """rate({y="zz",a="bb"}[5m]) * rate({}[5m])""" to
                """rate({y="zz", a="bb", job="grafana"}[5m]) * rate({job="grafana"}[5m])""",
            """{x="y"} |="yy" !~"xx"""" to """{x="y", job="grafana"} |="yy" !~"xx"""",
            """{x="y"} or {}""" to """{x="y", job="grafana"} or {job="grafana"}""",
            """max by (id) (rate({t=~"a|b"}[1m])) * on(id) group_right(t) sum by (id) (rate({} [5m])) * 1000""" to
                """max by (id) (rate({t=~"a|b", job="grafana"}[1m])) * on(id) group_right(t) """ +
                """sum by (id) (rate({job="grafana"} [5m])) * 1000""",
        )
    }

    @Test
    fun `adds the filter behind the labels that a parser gives`() {
        assertFiltered(
            """{foo="bar"} | logfmt""" to """{foo="bar"} | logfmt | job="grafana"""",
            """{foo="bar"} | logfmt | json""" to """{foo="bar"} | logfmt | json | job="grafana"""",
            """{foo="bar"} | logfmt | x="y"""" to """{foo="bar"} | logfmt | x="y" | job="grafana"""",
            """rate({foo="bar"} | logfmt [5m])""" to """rate({foo="bar"} | logfmt | job="grafana" [5m])""",
            """sum by(host) (rate({foo="bar"} | logfmt | x="y" | line_format "{{.status}}" [5m]))""" to
                """sum by(host) (rate({foo="bar"} | logfmt | x="y" | job="grafana" """ +
                """| line_format "{{.status}}" [5m]))""",
            """{foo="bar"} | logfmt | x="y" | label_format process="{{.process}}"""" to
                """{foo="bar"} | logfmt | x="y" | label_format process="{{.process}}" | job="grafana"""",
            """rate({x="y"} | logfmt [5m]) + rate({x="z"} | json [5m])""" to
                """rate({x="y"} | logfmt | job="grafana" [5m]) + rate({x="z"} | json | job="grafana" [5m])""",
            """sum_over_time({x="y"} | logfmt | unwrap size [5m])""" to
                """sum_over_time({x="y"} | logfmt | job="grafana" | unwrap size [5m])""",
            """rate(({x="y"} | logfmt)[5m])""" to """rate(({x="y"} | logfmt | job="grafana")[5m])""",
        )
    }

    /** Loki refuses an empty selector, so the filter must be in it. */
    @Test
    fun `adds the filter to all selectors if one of them is empty`() {
        assertFiltered(
            "{} | logfmt" to """{job="grafana"} | logfmt""",
            """{} | logfmt | x="y"""" to """{job="grafana"} | logfmt | x="y"""",
            """sum(rate({x="y"} | logfmt [5m])) + sum(rate({} [5m]))""" to
                """sum(rate({x="y", job="grafana"} | logfmt [5m])) + sum(rate({job="grafana"} [5m]))""",
        )
    }

    @Test
    fun `adds the filter to all selectors if one of them has the label`() {
        assertFiltered(
            """{job="x"} | logfmt""" to """{job="x", job="grafana"} | logfmt""",
            """rate({job="x"} | json [1m]) / rate({a="b"} | json [1m])""" to
                """rate({job="x", job="grafana"} | json [1m]) / rate({a="b", job="grafana"} | json [1m])""",
        )
    }

    /** Grafana writes the filter in front of such a query. */
    @Test
    fun `a selector without a parser gets the filter itself`() {
        assertFiltered(
            """sum(rate({x="y"} | logfmt [5m])) + sum(rate({x="z"} [5m]))""" to
                """sum(rate({x="y"} | logfmt | job="grafana" [5m])) + sum(rate({x="z", job="grafana"} [5m]))""",
        )
    }

    @Test
    fun `does not add a filter that is there, and gives it the operator of the user`() {
        assertFiltered(
            """{x="yy",job=`grafana`}""" to """{x="yy",job=`grafana`}""",
            """rate({job="grafana"}[1m])""" to """rate({job="grafana"}[1m])""",
            """{job!="grafana", x="y"}""" to """{job="grafana", x="y"}""",
        )
    }

    @Test
    fun `sends both filters if only their operators are different`() {
        val both = listOf(JOB, JOB.copy(operation = LabelMatcher.Operation.NOT_EQUALS)).map(LogqlFilter::Text)

        assertEquals("""{x="y", job="grafana", job!="grafana"}""", withFilters("""{x="y"}""", both))
        assertEquals("""{job="grafana", job!="grafana"}""", withFilters("""{job="grafana"}""", both))
        assertEquals("""{job!="grafana", job="grafana"}""", withFilters("""{job!="grafana"}""", both))
        assertEquals("""{job="grafana", job!="grafana"}""", withFilters("""{job=~"grafana"}""", both))
        assertEquals("""{x="y"} | json | job="grafana" | job!="grafana"""", withFilters("""{x="y"} | json""", both))
    }

    @Test
    fun `the macros of Grafana stay in the range`() {
        assertFiltered(
            *listOf("[\$__auto]", "[\$__interval]", "[ \$__range ]", "[\${__range_s}s]")
                .map { """rate({x="y"} | json $it)""" to """rate({x="y"} | json | job="grafana" $it)""" }
                .toTypedArray(),
        )
    }

    @Test
    fun `adds each of the filters`() {
        val filters =
            listOf(JOB, LabelMatcher(name = "host", value = "a.*", operation = LabelMatcher.Operation.NOT_MATCHES))

        assertEquals(
            """{x="y"} | json | job="grafana" | host!~"a.*"""",
            withFilters("""{x="y"} | json""", filters.map(LogqlFilter::Text)),
        )
        assertEquals("""{job="grafana", host!~"a.*"}""", withFilters("{}", filters.map(LogqlFilter::Text)))
    }

    /** A value can come from a link, and must not become a part of the query. */
    @Test
    fun `no value ends its text in the query`() {
        listOf("""a"b""", """a\"b""", """a\""", "a`b", "a\nb", """"} or {a="b"}""", "x` or y=`z").forEach { value ->
            val filter = listOf(LogqlFilter.Text(LabelMatcher("job", value)))

            val selector = checkNotNull(withFilters("""{x="y"}""", filter)).toBuilderQuery()
            val pipeline =
                checkNotNull(withFilters("""{x="y"} | json""", filter)).replace(oldValue = "| json ", newValue = "")
            assertEquals(listOf("y", value), selector?.run { matchers.map { it.value } })
            assertEquals(listOf(value), pipeline.toBuilderQuery()?.run { labelFilters.map { it.value } })
        }
    }

    /** A label can come from a link too, and LogQL has no quotes for it. */
    @Test
    fun `a label that is not a name gives no query`() {
        listOf("""a="b", x""", "", "a b", "1a", "a.b", "a|b", "ä", "a\n").forEach { label ->
            val text = LogqlFilter.Text(LabelMatcher(name = label, value = "v"))
            val amount = LogqlFilter.Amount(label = label, sign = ">", value = "1")

            listOf(text, amount).forEach { assertNull(label, withFilters("""{job="j"} | json""", listOf(it))) }
            assertNull(label, withFilters("""{job="j"}""", listOf(text)))
        }
    }

    @Test
    fun `compares a number, a duration and a size only behind a parser`() {
        val filters = listOf("5", "1m30s", "5.5KiB").map { LogqlFilter.Amount(label = "size", sign = ">=", value = it) }

        assertEquals(
            """{x="y"} | json | size>=5 | size>=1m30s | size>=5.5KiB""",
            withFilters("""{x="y"} | json""", filters),
        )
        assertNull(withFilters("""{x="y"}""", filters))
        assertNull(withFilters("""{size="1"} | json""", filters))
    }

    @Test
    fun `an amount that is a text gives no query`() {
        listOf("", "big", "5 or a=1", "5|", "\"5\"", "-").forEach { text ->
            val filter = LogqlFilter.Amount(label = "size", sign = "<", value = text)
            assertNull(text, withFilters("""{x="y"} | json""", listOf(filter)))
        }
    }

    @Test
    fun `gives no query if a part of the text is not readable`() {
        listOf("{foo=", """{foo="bar"} |""", """{foo="\q"}""", """rate({a="b"}[5m]) + rate({c=}[5m])""")
            .forEach { assertNull(it, filtered(it)) }
    }

    @Test
    fun `reads the other forms of a query`() {
        assertFiltered(
            """{instance="my-host.com:9100"}""" to """{instance="my-host.com:9100", job="grafana"}""",
            $$"""avg(rate({x="y"} [$__interval]))+ sum(rate({}[5m]))""" to
                $$"""avg(rate({x="y", job="grafana"} [$__interval]))+ sum(rate({job="grafana"}[5m]))""",
            """{x="y"} and {}""" to """{x="y", job="grafana"} and {job="grafana"}""",
            """{} | x="y"""" to """{job="grafana"} | x="y"""",
            """sum(rate({x="y"} [5m])) + sum(rate({} | logfmt [5m]))""" to
                """sum(rate({x="y", job="grafana"} [5m])) + sum(rate({job="grafana"} | logfmt [5m]))""",
            """{foo="bar"} | logfmt | line_format "{{status}}"""" to
                """{foo="bar"} | logfmt | job="grafana" | line_format "{{status}}"""",
            """sum(rate({job="grafana"} | logfmt [5m])) + sum(rate({job="grafana"} [5m]))""" to
                """sum(rate({job="grafana"} | logfmt [5m])) + sum(rate({job="grafana"} [5m]))""",
            """{job=`grafana`, x!=`y`} | logfmt | caller!=`handler.go:637`""" to
                """{job=`grafana`, x!=`y`} | logfmt | caller!=`handler.go:637`""",
        )
    }

    @Test
    fun `finds a filter with quotes in its value`() {
        val filter = listOf(LogqlFilter.Text(LabelMatcher(name = "foo", value = "\"bar\"")))

        listOf("""{foo=`"bar"`} | logfmt""", """{foo="\"bar\""} | logfmt""").forEach { query ->
            assertEquals(query, withFilters(query, filter))
        }
    }

    @Test
    fun `a query without a selector does not change`() {
        assertFiltered("vector(1)" to "vector(1)", "1 + 1" to "1 + 1")
        assertEquals("{foo=", withFilters("{foo=", emptyList()))
    }

    private fun assertFiltered(vararg texts: Pair<String, String>) {
        assertEquals(texts.map { it.second }, texts.map { filtered(it.first) })
    }

    private fun filtered(query: String) = withFilters(query, listOf(LogqlFilter.Text(JOB)))
}
