package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.dataOf
import org.dr460nf1r3.dragoneye.core.assistant.ready
import org.dr460nf1r3.dragoneye.core.assistant.series
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.MetricMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryToolsTest {
    @Test
    fun `gives the key numbers and the points of each series`() =
        runTest {
            val bench = AssistantBench(this)
            bench.viewer.result =
                ready(
                    dataOf(
                        series(listOf(1.0, 2.0, null, 6.123456789)),
                        series(emptyList(), labels = mapOf("job" to "b")),
                    ),
                )

            val content = bench.read(ToolName.QUERY_METRICS, """{"expression": "up", "from": "now-3h"}""").content

            assertTrue(content, "- {job=\"node\"}: min=1 max=6.12346 mean=3.04115 last=6.12346" in content)
            assertTrue(content, "from 2026-12-31T12:57:00+01:00 one value each 60s: 1 2 - 6.12346" in content)
            assertTrue(content, "- {job=\"b\"}: no values" in content)
            assertEquals(
                TimeWindow(from = "now-3h", to = "now"),
                bench.viewer.views
                    .single()
                    .window,
            )
        }

    /** The highest value is in no point that the model gets, so only the key numbers show it. */
    @Test
    fun `thins the points, but not the key numbers, and says how many series are missing`() =
        runTest {
            val bench = AssistantBench(this)
            val values = List(600) { if (it == 1) 99.0 else 1.0 }
            bench.viewer.result = ready(dataOf(*Array(23) { series(values, labels = mapOf("i" to "$it")) }))

            val content = bench.read(ToolName.QUERY_METRICS, """{"expression": "up"}""").content

            val points = content.lines().first { it.startsWith("  from") }
            assertEquals(60, points.substringAfter("s: ").split(" ").size)
            assertTrue(points, "one value each 600s" in points)
            assertTrue("max=99" in content && "99" !in points)
            assertTrue("[3 more are missing. Ask for less.]" in content)
        }

    @Test
    fun `an instant query gives rows with their labels`() =
        runTest {
            val bench = AssistantBench(this)
            bench.viewer.result = ready(dataOf(series(listOf(5.0))))

            val content = bench.read(ToolName.QUERY_METRICS, """{"expression": "up", "kind": "INSTANT"}""").content

            assertTrue(content, """- Time=2026-12-31T13:00:00+01:00, Value{job="node"}=5""" in content)
        }

    @Test
    fun `the message of Prometheus helps the model to correct its query`() =
        runTest {
            val bench = AssistantBench(this)
            bench.viewer.result = PanelState.Failed(StackError.QueryFailed("unknown function rat"))
            val whole = bench.read(ToolName.QUERY_METRICS, """{"expression": "rat(up)"}""")

            bench.viewer.result = ready(PanelData(emptyList(), errors = mapOf("A" to "bad_data: timeout")))
            val part = bench.read(ToolName.QUERY_METRICS, """{"expression": "up"}""")

            assertTrue(whole.isError && "The query failed: unknown function rat" in whole.content)
            assertTrue(part.isError && "A query failed: bad_data: timeout" in part.content)
        }

    @Test
    fun `a period that is no period sends nothing`() =
        runTest {
            val bench = AssistantBench(this)

            val metrics = bench.read(ToolName.QUERY_METRICS, """{"expression": "up", "from": "yesterday"}""")
            val logs = bench.read(ToolName.QUERY_LOGS, """{"expression": "{a=\"b\"}", "from": "now", "to": "now-1h"}""")
            val empty = bench.read(ToolName.QUERY_METRICS, """{"expression": " "}""")

            assertTrue(metrics.content, metrics.isError && "is no period" in metrics.content)
            assertTrue(logs.isError && "is no period" in logs.content)
            assertTrue(empty.isError && "The expression is empty." in empty.content)
            assertEquals(0, bench.viewer.views.size + bench.logs.asked)
        }

    @Test
    fun `gives the newest lines with their stream, and says if there are more`() =
        runTest {
            val bench = AssistantBench(this)
            val nodes = LogStream(mapOf("job" to "node"))
            bench.logs.stored +=
                listOf(
                    LogLine(NOW.minusSeconds(3), "old", nodes),
                    LogLine(NOW.minusSeconds(2), "two\nlines", nodes),
                    LogLine(NOW.minusSeconds(1), "new", LogStream(mapOf("job" to "web"))),
                )

            val lines =
                bench.read(ToolName.QUERY_LOGS, """{"expression": "{job=~\".+\"}", "limit": 2}""").content.lines()

            assertEquals(
                TimeRange(start = NOW - HOUR, end = NOW) to "loki",
                bench.logs.queries
                    .single()
                    .run { range to source },
            )
            assertEquals(
                listOf("Stream 0: {job=\"web\"}", "Stream 1: {job=\"node\"}"),
                lines.subList(fromIndex = 2, toIndex = 4),
            )
            assertEquals("2026-12-31T12:59:59+01:00 0 new", lines[5])
            assertEquals("2026-12-31T12:59:58+01:00 1 two\\nlines", lines[6])
            assertTrue(lines[7].startsWith("[The server has more."))
        }

    @Test
    fun `a LogQL query for numbers gives series`() =
        runTest {
            val bench = AssistantBench(this)
            bench.viewer.result = ready(dataOf(series(listOf(3.0, 4.0))))
            val expression = """sum by (level) (count_over_time({job=\"node\"}[5m]))"""

            val content = bench.read(ToolName.QUERY_LOGS, """{"expression": "$expression", "limit": 5000}""").content

            assertTrue(content, "max=4" in content)
            assertEquals(emptyList<Any>(), bench.logs.queries)
            val row =
                bench.viewer.views
                    .single()
                    .resolved
                    .rows
                    .single()
            val panel = row.panels.single()
            assertEquals("loki", panel.targets.single().sourceUid)
        }

    @Test
    fun `a query for lines has a limit`() =
        runTest {
            val bench = AssistantBench(this)

            val result = bench.read(ToolName.QUERY_LOGS, """{"expression": "{a=\"b\"}", "limit": 201}""")

            assertTrue(result.isError && "The limit is 1 to 200." in result.content)
            assertTrue(bench.read(ToolName.QUERY_LOGS, LINES, PROFILE.copy(lokiUid = null)).isError)
        }

    @Test
    fun `finds metrics, labels and values`() =
        runTest {
            val bench = AssistantBench(this)
            bench.metrics.metrics["node_cpu"] = MetricMetadata(type = "counter", help = "Seconds")
            bench.metrics.metrics["up"] = MetricMetadata(type = "gauge", help = "State")
            bench.metrics.labels["job"] = listOf("node", "web")

            val metrics = bench.read(ToolName.FIND_METRICS, """{"search": "cpu"}""").content
            val labels = bench.read(ToolName.FIND_METRICS, """{"selector": "up"}""").content
            val values = bench.read(ToolName.FIND_METRICS, """{"selector": "up", "label": "job"}""").content

            assertTrue("node_cpu (counter): Seconds" in metrics && "up" !in metrics)
            assertEquals("job", labels.lines()[1])
            assertEquals(listOf("node", "web"), values.lines().subList(fromIndex = 1, toIndex = 3))
            assertTrue("labelValues(job, up)" in bench.metrics.requests)
        }

    @Test
    fun `finds the labels of the logs and their values`() =
        runTest {
            val bench = AssistantBench(this)
            bench.logs.stored += LogLine(NOW.minusSeconds(3), "a", LogStream(mapOf("job" to "node")))

            val names = bench.read(ToolName.FIND_LOG_LABELS).content
            val values =
                bench.read(ToolName.FIND_LOG_LABELS, """{"label": "job", "selector": "{job=\"node\"}"}""").content

            assertEquals("job" to "node", names.lines()[1] to values.lines()[1])
            assertEquals("values(job, loki, {job=\"node\"})", bench.logs.labelRequests.last())
            assertFalse("node" in names)
        }

    private companion object {
        const val LINES = """{"expression": "{a=\"b\"}"}"""
    }
}
