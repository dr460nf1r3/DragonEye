package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.data.loki.LokiVariableQuery.FieldValues
import org.dr460nf1r3.dragoneye.data.loki.LokiVariableQuery.Names
import org.dr460nf1r3.dragoneye.data.loki.LokiVariableQuery.Values
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * Ported from `src/migrations/variableQueryMigrations.test.ts` and from the tests of `metricFindQuery` in
 * `src/datasource.test.ts` of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
class LokiVariableQueryTest {
    @Test
    fun `reads the functions of an older dashboard`() {
        val expected =
            mapOf(
                "label_names()" to Names,
                "label_names() " to Names,
                "label_values(label)" to Values(label = "label", selector = null),
                "label_values(\$label)" to Values(label = "\$label", selector = null),
                "label_values(log stream selector, label)" to Values(label = "label", selector = "log stream selector"),
                "label_values(\$b, label)" to Values(label = "label", selector = "\$b"),
                """label_values({b="bar"}, label)""" to Values(label = "label", selector = """{b="bar"}"""),
                """label_values({a="b", c=~"d,e"},f)""" to Values(label = "f", selector = """{a="b", c=~"d,e"}"""),
                "label_values({}, label)" to Values(label = "label", selector = null),
            )

        assertEquals(expected, expected.keys.associateWith { queryOf(it) })
    }

    @Test
    fun `an unknown function has no options`() {
        listOf("", "incorrect_query", "label_names(x)", "label_values()", "label_values(a-b)", "up label_names()")
            .forEach { assertEquals(it, null, queryOf(it)) }
    }

    @Test
    fun `reads the form that the editor of Grafana saves`() {
        val stream = """{app="x"} | pattern "<method> <path>""""

        assertEquals(Names, queryOf(type = "0"))
        assertEquals(Values(label = "job", selector = null), queryOf(type = "1", label = "job"))
        assertEquals(Values(label = "job", selector = stream), queryOf(type = "1", label = "job", stream = stream))
        assertEquals(Values(label = "job", selector = null), queryOf(type = null, label = "job", stream = ""))
        assertEquals(
            FieldValues(field = "method", query = stream),
            queryOf(type = "2", label = " method", stream = "$stream "),
        )
    }

    /** Loki would search the field in all lines. */
    @Test
    fun `a query that is not complete has no options`() {
        val stream = """{app="x"}"""

        val incomplete =
            listOf(
                queryOf(type = "1", stream = stream),
                queryOf(type = "2", label = "field"),
                queryOf(type = "2", stream = stream),
                queryOf(type = "2", label = " ", stream = stream),
                queryOf(type = "2", label = "field", stream = " "),
                queryOf(type = "2", label = "field", stream = "{}"),
            )

        assertEquals(List(incomplete.size) { null }, incomplete)
    }

    private fun queryOf(text: String) = LokiVariableQuery.parse(queryWith(text))

    private fun queryOf(
        type: String?,
        label: String? = null,
        stream: String? = null,
    ): LokiVariableQuery? {
        val fields = mapOf("type" to type, "label" to label, "stream" to stream)
        return LokiVariableQuery
            .parse(queryWith(fields = fields.mapNotNull { (key, it) -> it?.let { key to it } }.toMap()))
    }

    private fun queryWith(
        text: String = "",
        fields: Map<String, String> = emptyMap(),
    ) = SourceVariables.Query(
        source = "loki",
        text = text,
        fields = fields,
        range = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(1)),
    )
}
