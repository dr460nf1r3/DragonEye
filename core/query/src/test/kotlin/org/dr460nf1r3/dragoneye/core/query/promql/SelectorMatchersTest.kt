package org.dr460nf1r3.dragoneye.core.query.promql

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectorMatchersTest {
    /**
     * Ported from the test of `exportToAbstractQuery` in `packages/grafana-prometheus/src/language_provider.test.ts` of
     * the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only). The name of the metric is left out here.
     */
    @Test
    fun `gives the matchers of a selector`() {
        assertMatchers(
            """metric_name{label1="value1", label2!="value2", label3=~"value3", label4!~"value4"}""",
            """label1="value1"""",
            """label2!="value2"""",
            """label3=~"value3"""",
            """label4!~"value4"""",
        )
    }

    @Test
    fun `gives the matchers of all selectors one time`() {
        assertMatchers(
            $$"""sum(rate(a{job="api", code=~"5.."}[$__rate_interval])) / sum(rate(b{job="api", env="x"}[5m]))""",
            """job="api"""",
            """code=~"5.."""",
            """env="x"""",
        )
    }

    /** No log line can have both values. */
    @Test
    fun `a label with two values is left out`() {
        assertMatchers("""a{job="x", env="e"} / b{job="y", env="e"}""", """env="e"""")
    }

    @Test
    fun `reads the escapes of a value`() {
        assertMatchers("""a{b='it\'s "\\d"'}""", """b="it's \"\\d\""""")
    }

    /** The label of a stream cannot have such a name. */
    @Test
    fun `leaves out names that Loki does not have`() {
        assertMatchers("""{"my.metric", "my.label"="a", __name__=~"b", job="c"}""", """job="c"""")
    }

    @Test
    fun `a query without a selector or with an error has no other matchers`() {
        assertMatchers("1 + 1")
        assertMatchers("")
        assertMatchers("""a{b="c", d=""", """b="c"""")
    }

    private fun assertMatchers(
        query: String,
        vararg expected: String,
    ) {
        assertEquals(expected.toList(), labelMatchersIn(query).map { "$it" })
    }
}
