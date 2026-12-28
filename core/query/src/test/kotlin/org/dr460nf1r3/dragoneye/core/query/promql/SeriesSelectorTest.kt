package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.junit.Assert.assertEquals
import org.junit.Test

class SeriesSelectorTest {
    @Test
    fun `finds each selector with its matchers`() {
        val expression = """sum by (job) (rate(http_requests_total{job="api",code!~"2.."}[5m])) / on () up"""

        val expected =
            listOf(
                SeriesSelector(
                    metric = "http_requests_total",
                    matchers =
                        listOf(
                            LabelMatcher(name = "job", value = "api"),
                            LabelMatcher(name = "code", value = "2..", operation = Operation.NOT_MATCHES),
                        ),
                ),
                SeriesSelector(metric = "up", matchers = emptyList()),
            )
        assertEquals(expected, selectorsIn(expression))
    }

    @Test
    fun `reads a range that is a variable of Grafana`() {
        assertEquals(listOf("a_total"), selectorsIn($$"rate(a_total[$__rate_interval])").map { it.metric })
    }

    @Test
    fun `removes the escapes of each kind of text`() {
        val expression = """up{a="1\\.2", b='it\'s', c=`1\.2`, d="x\ny"}"""

        assertEquals(
            listOf("1\\.2", "it's", "1\\.2", "x\ny"),
            selectorsIn(expression).single().matchers.map { it.value },
        )
    }

    @Test
    fun `reads a name in the braces and a name that needs quotes`() {
        assertEquals(
            SeriesSelector("up", listOf(LabelMatcher(name = "job", value = "node"))),
            selectorsIn("""{__name__="up", job="node"}""").single(),
        )
        assertEquals(
            SeriesSelector("http.requests", listOf(LabelMatcher(name = "my.job", value = "node"))),
            selectorsIn("""{"http.requests", "my.job"="node"}""").single(),
        )
    }

    @Test
    fun `an expression without a metric has no selector`() {
        listOf("vector(1)", """{__name__=~"up|down"}""", """{job="node"}""", "", "sum(").forEach {
            assertEquals(it, emptyList<SeriesSelector>(), selectorsIn(it))
        }
    }
}
