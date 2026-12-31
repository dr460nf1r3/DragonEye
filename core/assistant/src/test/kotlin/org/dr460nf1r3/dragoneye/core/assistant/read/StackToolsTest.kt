package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class StackToolsTest {
    @Test
    fun `lists the rules with their state and error`() =
        runTest {
            val bench = AssistantBench(this)
            val evaluation =
                Rule.Evaluation(health = Rule.Health.OK, lastError = null, duration = 1.seconds, lastAt = NOW)
            val alerting =
                Rule.Alerting(
                    name = "DiskFull",
                    expression = "disk > 90",
                    labels = emptyMap(),
                    evaluation = evaluation,
                    state = Rule.State.FIRING,
                    pendingPeriod = 5.minutes,
                    annotations = emptyMap(),
                    alerts = emptyList(),
                )
            val broken = evaluation.copy(health = Rule.Health.ERROR, lastError = "many-to-many")
            val recording =
                Rule.Recording(name = "job:up", expression = "sum(up)", labels = emptyMap(), evaluation = broken)
            bench.rules.groups +=
                RuleGroup(
                    name = "g",
                    file = "f",
                    interval = 1.minutes,
                    evaluationDuration = 1.seconds,
                    lastEvaluation = NOW,
                    rules = listOf(alerting, recording),
                )

            val all = bench.read(ToolName.LIST_RULES).content
            val failed = bench.read(ToolName.LIST_RULES, """{"health": ["ERROR"]}""").content

            assertTrue(all, "- DiskFull [alert FIRING, waits 300s] health=OK expression=disk > 90" in all)
            assertTrue(all, "- job:up [recording] health=ERROR expression=sum(up) error=many-to-many" in all)
            assertTrue("DiskFull" !in failed && "job:up" in failed)
        }

    @Test
    fun `lists the targets with their error, the ones that are down first`() =
        runTest {
            val bench = AssistantBench(this)
            val up =
                ScrapeTarget(
                    pool = "node",
                    url = "http://a:9100",
                    labels = mapOf("job" to "node"),
                    health = ScrapeTarget.Health.UP,
                    lastError = null,
                    lastScrape = null,
                    scrapeDuration = 1.seconds,
                    interval = "15s",
                )
            val down =
                up
                    .copy(
                        url = "http://b:9100",
                        health = ScrapeTarget.Health.DOWN,
                        lastError = "refused",
                        lastScrape = NOW,
                    )
            bench.targets.targets += listOf(up, down)

            val lines = bench.read(ToolName.LIST_TARGETS).content.lines()

            assertEquals(
                "- http://b:9100 [DOWN] pool=node last scrape 2026-12-31T13:00:00+01:00 labels={job=\"node\"} " +
                    "error=refused",
                lines[2],
            )
            assertTrue(lines[3], "http://a:9100 [UP] pool=node last scrape never" in lines[3])
        }

    /** One service that does not answer must not hide the others. */
    @Test
    fun `reads the health of each service, also if one has a problem`() =
        runTest {
            val bench = AssistantBench(this)
            val health = bench.health.health
            bench.health.health =
                health.copy(
                    grafana = Reading.Failed(StackError.Unreachable),
                    prometheus =
                        health.prometheus
                            .copy(targets = Reading.Known(PrometheusHealth.Share(failed = 2, total = 5))),
                )

            val result = bench.read(ToolName.STACK_HEALTH)

            assertEquals(false, result.isError)
            assertTrue(result.content, "Grafana: FAILED. The server is unreachable." in result.content)
            assertTrue("Targets that are down: 2 of 5" in result.content)
            assertTrue("Relay: The profile does not have it." in result.content)
            assertTrue("Prometheus: version 3.16.0" in result.content)
            assertTrue("cluster DISABLED with 0 peers" in result.content)
        }

    @Test
    fun `lists the annotations of a period`() =
        runTest {
            val bench = AssistantBench(this)
            val event =
                ChartEvent.Annotation(
                    start = NOW - HOUR,
                    end = NOW,
                    text = "Deployed",
                    tags = listOf("deploy"),
                    color = "red",
                    id = 4,
                    dashboardUid = "nodes",
                    panelId = 7,
                    author = "dragon",
                )
            bench.annotations.listed = Outcome.Success(listOf(event))

            val content = bench.read(ToolName.LIST_ANNOTATIONS, """{"tags": ["deploy"], "from": "now-2d"}""").content

            val line =
                "- id=4 2026-12-31T12:00:00+01:00 to 2026-12-31T13:00:00+01:00 dashboard=nodes panel=7 tags=[deploy] " +
                    "author=dragon text=Deployed"
            assertTrue(content, line in content)
            val request = bench.annotations.listRequests.single()
            assertEquals(listOf("deploy") to NOW - HOUR.multipliedBy(48), request.tags to request.range?.start)
        }
}
