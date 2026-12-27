package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.Clock
import java.time.Duration

/** Each role may read all of it, so a role that loses a right with a new Grafana is an error here. */
@RunWith(Parameterized::class)
class PrometheusReadStackTest(
    user: StackUser,
) {
    private val http = StackHttp(user)
    private val profile = TestStack.profile
    private val catalog = ProxyPromqlCatalog(http, ParserThreads())
    private val now = Clock.systemUTC().instant()
    private val range = TimeRange(start = now - Duration.ofMinutes(5), end = now)

    @Test
    fun `gives the names for the completion`() =
        runTest {
            assertEquals(listOf("node_load1", "node_load15"), catalog.metrics(profile, range, "load1").expectSuccess())
            assertTrue("mode" in catalog.labelNames(profile, range, "node_cpu_seconds_total").expectSuccess())
            val jobs =
                catalog.labelValues(
                    profile = profile,
                    range = range,
                    label = "job",
                    selector = """{instance="127.0.0.1:9100"}""",
                )
            assertEquals(listOf("node"), jobs.expectSuccess())
            assertEquals("gauge", catalog.metadata(profile).expectSuccess()["node_load1"]?.type)
        }

    @Test
    fun `gives the targets and the rules`() =
        runTest {
            val targets = ProxyTargetSource(http, ParserThreads()).targets(profile).expectSuccess()
            val rules = ProxyRuleSource(http, ParserThreads()).rules(profile).expectSuccess().flatMap { it.rules }

            assertEquals(ScrapeTarget.Health.DOWN, targets.single { it.pool == "missing" }.health)
            val firing = rules.single { it.name == "AlwaysFiring" } as Rule.Alerting
            assertEquals(1, firing.alerts.size)
        }

    @Test
    fun `gives the health of Prometheus and the metrics of Alertmanager`() =
        runTest {
            val source = ProxyPrometheusHealth(http, ParserThreads())
            val health = source.health(profile)
            val metrics = source.alertmanager(profile)

            val parts = with(health) { listOf(version, runtime, storage, targets, rules) }
            (parts + metrics.configuration + metrics.failures).forEach { assertTrue("$it", it is Reading.Known) }
            assertTrue((health.storage as Reading.Known).value.bytes > 0)
            assertEquals(0, (health.rules as Reading.Known).value.failed)
        }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun users(): List<StackUser> = StackUser.entries
    }
}
