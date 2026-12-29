package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock

/** Prometheus itself says if a changed query is valid and which series it has. */
class PrometheusFilterStackTest {
    private val source = PrometheusVariables(StackHttp(StackUser.VIEWER), ParserThreads())
    private val range = Clock.systemUTC().instant().let { TimeRange(start = it.minusSeconds(FIVE_MINUTES), end = it) }

    @Test
    fun `each form of a query only has the filtered series`() =
        runTest {
            val filter = LabelFilter("job", operator = Operator.EQUAL, values = listOf("node"))

            assertEquals(QUERIES.associateWith { setOf("node") }, QUERIES.associateWith { jobsOf(it, filter) })
        }

    @Test
    fun `each operator selects the same series as in Prometheus`() =
        runTest {
            val all = jobsOf("up")
            val expected =
                mapOf(
                    Operator.EQUAL to all.filter { it == "node" },
                    Operator.NOT_EQUAL to all.filter { it != "node" },
                    Operator.MATCHES to all.filter { it == "node" },
                    Operator.NOT_MATCHES to all.filter { it != "node" },
                    Operator.ONE_OF to all.filter { it == "node" },
                    Operator.NONE_OF to all.filter { it != "node" },
                ).mapValues { (_, jobs) -> jobs.toSet() }

            assertEquals(expected.keys, source.operators.toSet())
            assertEquals(
                expected,
                source.operators.associateWith { jobsOf("up", LabelFilter("job", it, listOf("node"))) },
            )
        }

    /** A label can have any text, and a link can give any text to a filter. */
    @Test
    fun `no value of a filter ends its text in the query`() =
        runTest {
            val attacks =
                listOf(
                    """x"} or up{job="node""",
                    """x\"} or up{job="node""",
                    "x\\",
                    "x\"} or up #",
                    "x\n\"} or up",
                    "x'} or up{job='node",
                    "x`} or up{job=`node",
                )

            listOf(Operator.EQUAL, Operator.ONE_OF).forEach { operator ->
                val jobs = attacks.associateWith { jobsOf("up", LabelFilter("job", operator, listOf(it))) }
                assertEquals("$operator", attacks.associateWith { emptySet<String>() }, jobs)
            }
        }

    private suspend fun jobsOf(
        query: String,
        vararg filters: LabelFilter,
    ): Set<String> {
        val filtered = checkNotNull(source.filtered(query, filters.toList())) { query }
        val request =
            SourceVariables.Query(
                source = "prometheus",
                text = "query_result($filtered)",
                fields = emptyMap(),
                range = range,
            )
        val series = source.options(TestStack.profile, request).expectSuccess()
        return series.mapNotNullTo(mutableSetOf()) { JOB.find(it.value)?.run { groupValues[1] } }
    }

    private companion object {
        const val FIVE_MINUTES = 300L
        val JOB = Regex("""job="([^"]+)"""")
        val QUERIES =
            listOf(
                "up",
                "up{}",
                """up{job!="x",}""",
                """{"up"}""",
                """{"up", instance!=""}""",
                """{__name__=~"up|node_load1"}""",
                "up offset 1s",
                "up @ end()",
                "sum by (job) (rate(process_cpu_seconds_total[1m]))",
                "sum(count_over_time(up[1m:15s])) by (job)",
                "topk(3, up) or up",
                "up * on (job) group_left () count by (job) (up)",
                """label_replace(up, "x", "z", "job", "(.*)") # up{job="grafana"}""",
                """(up == bool 1) unless on (job) up{job="x"}""",
                "avg_over_time((up)[1m:])",
            )
    }
}
