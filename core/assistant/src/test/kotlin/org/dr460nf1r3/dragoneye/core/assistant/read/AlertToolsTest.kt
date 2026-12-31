package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.silence
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AlertToolsTest {
    @Test
    fun `lists the alerts with everything that another tool needs, the worst first`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += alert("Slow", severity = "warning")
            bench.alerts.alerts +=
                alert("DiskFull", state = AlertState.SILENCED).copy(silencedBy = listOf(SilenceId("s1")))

            val lines = bench.read(ToolName.LIST_ALERTS).content.lines()

            assertEquals("It is 2026-12-31T13:00:00+01:00 now. The times are in the zone Europe/Berlin.", lines[1])
            assertEquals(
                "- DiskFull [CRITICAL] SILENCED by s1 since 2026-12-31T12:00:00+01:00 fingerprint=DiskFull-a " +
                    """labels={alertname="DiskFull", instance="a", severity="critical"} summary=DiskFull on a""",
                lines[2],
            )
            assertTrue(lines[3], lines[3].startsWith("- Slow [WARNING] ACTIVE since"))
        }

    @Test
    fun `filters the alerts and says so if there is none`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += listOf(alert("Slow", severity = "warning"), alert("DiskFull", instance = "b"))

            val found =
                bench.read(ToolName.LIST_ALERTS, """{"severities": ["CRITICAL"], "matchers": ["instance=~\"b|c\""]}""")
            val none = bench.read(ToolName.LIST_ALERTS, """{"states": ["SILENCED"]}""")
            val wrong = bench.read(ToolName.LIST_ALERTS, """{"matchers": ["instance"]}""")

            assertTrue("DiskFull" in found.content && "Slow" !in found.content)
            assertTrue("[Nothing found.]" in none.content)
            assertTrue(wrong.isError && "`instance` is no matcher" in wrong.content)
        }

    @Test
    fun `a long list says how many alerts are missing`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts +=
                List(AssistantLimits.ROWS + 5) {
                    alert(name = "A", instance = "$it").copy(labels = mapOf("i" to "$it"), annotations = emptyMap())
                }

            val content = bench.read(ToolName.LIST_ALERTS).content

            assertTrue(content, "[The result is cut here." in content || "[5 more are missing." in content)
        }

    @Test
    fun `reads the history of a period and says if the relay has more`() =
        runTest {
            val bench = AssistantBench(this)
            val past = occurrence()
            bench.history.answer =
                { Outcome.Success(HistoryPage(listOf(past, past.copy(resolvedAt = null)), next = 9)) }

            val input = """{"from": "2026-12-30T00:00:00", "to": "now-1h", "matchers": ["job=\"node\""]}"""
            val lines = bench.read(ToolName.ALERT_HISTORY, input).content.lines()

            val query = bench.history.queries.single()
            assertEquals(TimeRange(start = Instant.parse("2026-12-29T23:00:00Z"), end = NOW - HOUR), query.range)
            assertEquals(listOf(LabelMatcher(name = "job", value = "node")), query.matchers)
            assertTrue(lines[2], "fired 2026-12-31T11:00:00+01:00, resolved 2026-12-31T12:00:00+01:00" in lines[2])
            assertTrue(lines[3], "no end known" in lines[3])
            assertTrue(lines[4], lines[4].startsWith("[The server has more."))
        }

    @Test
    fun `lists the silences that are not over`() =
        runTest {
            val bench = AssistantBench(this)
            bench.silences.silences += listOf(silence("s1"), silence("old", SilenceState.EXPIRED))

            val now = bench.read(ToolName.LIST_SILENCES).content
            val expired = bench.read(ToolName.LIST_SILENCES, """{"states": ["EXPIRED"]}""").content

            assertTrue(now, "- id=s1 ACTIVE from 2026-12-31T12:00:00+01:00 to 2026-12-31T14:00:00+01:00" in now)
            assertTrue("matchers=[alertname=\"DiskFull\"] creator=another comment=New disk" in now)
            assertFalse("id=old" in now)
            assertTrue("id=old" in expired && "id=s1" !in expired)
        }

    private fun occurrence() =
        AlertOccurrence(
            id = 1,
            fingerprint = Fingerprint("f"),
            labels = mapOf("alertname" to "DiskFull"),
            annotations = emptyMap(),
            startedAt = NOW - HOUR.multipliedBy(2),
            resolvedAt = NOW - HOUR,
            notifiedAt = NOW,
            generatorUrl = null,
        )
}
