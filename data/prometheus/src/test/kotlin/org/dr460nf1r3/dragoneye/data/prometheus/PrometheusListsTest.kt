package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

class PrometheusListsTest {
    private var body = ""
    private val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, body)) }
    private val targets = ProxyTargetSource(http, ParserThreads())
    private val rules = ProxyRuleSource(http, ParserThreads())

    @Test
    fun `reads the targets`() =
        runTest {
            body = recorded("targets")

            val (missing, node) = targets.targets(SAMPLE_PROFILE).expectSuccess()

            assertEquals(ScrapeTarget.Health.DOWN to ScrapeTarget.Health.UP, missing.health to node.health)
            assertTrue(missing.lastError.orEmpty().endsWith("connection refused"))
            val expected =
                ScrapeTarget(
                    pool = "node",
                    url = "http://127.0.0.1:9100/metrics",
                    labels = mapOf("instance" to "127.0.0.1:9100", "job" to "node"),
                    health = ScrapeTarget.Health.UP,
                    lastError = null,
                    lastScrape = Instant.parse("2026-12-27T08:16:43.831093698Z"),
                    scrapeDuration = 16_166_219.nanoseconds,
                    interval = "5s",
                )
            assertEquals(expected, node)
            assertEquals(ApiRequest(Method.GET, "$API/targets", listOf("state" to "active")), http.requests.single())
        }

    @Test
    fun `a target without a scrape has no time`() =
        runTest {
            body =
                """{"status":"success","data":{"activeTargets":[{"scrapePool":"a","scrapeUrl":"http://a/metrics",""" +
                """"health":"unknown","lastScrape":"0001-01-01T00:00:00Z"}]}}"""

            val target = targets.targets(SAMPLE_PROFILE).expectSuccess().single()

            assertNull(target.lastScrape)
            assertEquals(ScrapeTarget.Health.UNKNOWN, target.health)
        }

    @Test
    fun `reads the alerting rules with their alerts`() =
        runTest {
            body = recorded("rules")

            val group = rules.rules(SAMPLE_PROFILE).expectSuccess().single()

            assertEquals("dragoneye-test" to 5.seconds, group.name to group.interval)
            assertEquals(Instant.parse("2026-12-27T08:16:43.447210595Z"), group.lastEvaluation)
            val rule = group.rules.last() as Rule.Alerting
            assertEquals("TargetDown" to "up == 0", rule.name to rule.expression)
            assertEquals(10.seconds to Rule.State.FIRING, rule.pendingPeriod to rule.state)
            assertEquals(Rule.Health.OK to null, rule.evaluation.health to rule.evaluation.lastError)
            val alert = rule.alerts.single()
            assertEquals("127.0.0.1:9199", alert.labels["instance"])
            assertEquals(Instant.parse("2026-12-27T08:09:38Z") to "0e+00", alert.since to alert.value)
            assertEquals(ApiRequest(Method.GET, "$API/rules"), http.requests.single())
        }

    /** The test stack only has alerting rules without errors. Prometheus writes the time in the zone of its server. */
    @Test
    fun `reads a recording rule with an error and a new alerting rule`() =
        runTest {
            body =
                """
                {"status":"success","data":{"groups":[{"name":"g","file":"f","interval":60,"evaluationTime":0,
                "lastEvaluation":"2026-12-27T09:16:43+01:00","rules":[
                {"type":"recording","name":"job:up:sum","query":"sum(up)","health":"err","lastError":"many-to-many",
                "evaluationTime":0.5,"lastEvaluation":"2026-12-27T09:16:43+01:00"},
                {"type":"alerting","state":"unknown","name":"New","query":"up","duration":300,"health":"unknown",
                "lastEvaluation":"0001-01-01T00:00:00Z","alerts":[]}]}]}}
                """.trimIndent()

            val (recording, alerting) =
                rules
                    .rules(SAMPLE_PROFILE)
                    .expectSuccess()
                    .single()
                    .rules

            val time = Instant.parse("2026-12-27T08:16:43Z")
            val failed =
                Rule.Evaluation(
                    health = Rule.Health.ERROR,
                    lastError = "many-to-many",
                    duration = 0.5.seconds,
                    lastAt = time,
                )
            val expected =
                Rule.Recording(
                    name = "job:up:sum",
                    expression = "sum(up)",
                    labels = emptyMap(),
                    evaluation = failed,
                )
            assertEquals(expected, recording)
            val waiting =
                Rule.Evaluation(
                    health = Rule.Health.UNKNOWN,
                    lastError = null,
                    duration = Duration.ZERO,
                    lastAt = null,
                )
            assertEquals(waiting, alerting.evaluation)
            assertEquals(Rule.State.INACTIVE, (alerting as Rule.Alerting).state)
        }

    @Test
    fun `an unexpected answer is malformed`() =
        runTest {
            val target = """{"scrapePool":"a","scrapeUrl":"b","health":"up","lastScrape":"yesterday"}"""
            listOf(
                "<html>",
                """{"status":"success","data":{"other":[]}}""",
                """{"status":"success","data":{"activeTargets":[$target]}}""",
            ).forEach { text ->
                body = text

                val error = (targets.targets(SAMPLE_PROFILE) as Outcome.Failure).error
                assertTrue("$text: $error", error is StackError.Malformed)
            }
        }

    private companion object {
        const val API = "/api/datasources/proxy/uid/prometheus/api/v1"
    }
}
