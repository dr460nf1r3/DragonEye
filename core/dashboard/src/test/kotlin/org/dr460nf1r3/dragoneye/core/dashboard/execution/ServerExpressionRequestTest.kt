package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerExpressionRequestTest {
    private val query = target("up")
    private val otherSource = target("").copy(refId = "C", sourceUid = "sql")
    private val math = expression("\$A * \$factor")

    @Test
    fun `sends an expression with the queries that it uses`() {
        assertEquals(listOf("A", "C", "B"), sentBy(query, otherSource, math))
        assertEquals("A classic condition has no text", listOf("A", "B"), sentBy(query, expression("")))
        assertEquals("Only an expression can need the other source", listOf("A"), sentBy(query, otherSource))
        assertEquals(emptyList<PanelRequest>(), requestsOf(otherSource))
    }

    /** A list has the format of Grafana for a text without a data source, and not the one of Prometheus. */
    @Test
    fun `replaces the variables and leaves the reference IDs`() {
        val sent = requestsOf(query, math, expression("\$job")).single().targets

        assertEquals(listOf("up", "\$A * 2", "{a.b,c}"), sent.map { it.expression })
    }

    @Test
    fun `replaces the interval, which no data source does for an expression`() {
        val resample = expression("A").copy(resampleWindow = "\$__interval")

        val request = requestsOf(query, resample, expression("\$A / \$__interval_ms")).single()

        assertEquals("15s", request.targets[1].resampleWindow)
        assertEquals("\$A / 15000", request.targets[2].expression)
    }

    @Test
    fun `an expression does not change the minimum interval of the panel`() {
        val slow = query.copy(sourceUid = "slow")

        assertEquals(60_000L, requestsOf(slow, math).single().intervalMilliseconds)
        assertEquals("Only a formula", 5_000L, requestsOf(math).single().intervalMilliseconds)
    }

    private fun expression(text: String) = target(text).copy(refId = "B", sourceUid = "__expr__")

    private fun sentBy(vararg targets: Target) = requestsOf(*targets).single().targets.map { it.refId }

    private fun requestsOf(vararg targets: Target): List<PanelRequest> {
        lateinit var requests: List<PanelRequest>
        runTest {
            val bench = EngineBench(this)
            val variables =
                listOf(
                    customVariable("factor", optionsOf("2")),
                    customVariable("job", optionsOf("a.b", "c"), MULTI).copy(saved = chosen("a.b", "c")),
                )
            val dashboard = dashboard(rowOf(panel("1").copy(targets = targets.toList())), variables = variables)
            val resolved = bench.resolve(dashboard.copy(scrapeIntervals = mapOf("slow" to "1m")))
            bench.viewer.panels(viewOf(resolved, "1")).last()
            requests = bench.panels.requests
        }
        return requests
    }
}
