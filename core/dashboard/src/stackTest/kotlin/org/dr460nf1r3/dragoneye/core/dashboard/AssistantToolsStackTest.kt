package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * What the assistant reads as a Viewer. `data:relay` and `data:health` prove the history and the health, which need no
 * dashboard engine.
 */
class AssistantToolsStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)
    private val toolbox = WiredAssistant(app, app.authentication.http).toolbox

    @Before
    fun signIn() {
        runTest {
            assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))
        }
    }

    @Test
    fun `finds the alert of a target that is down, its rule and its target`() =
        runTest {
            val alerts =
                eventually(read = { read(ToolName.LIST_ALERTS, """{"matchers": ["alertname=\"TargetDown\""]}""") }) {
                    "TargetDown" in it
                }

            assertTrue(alerts, """instance="127.0.0.1:9199"""" in alerts)
            assertTrue("[alert FIRING" in read(ToolName.LIST_RULES, """{"search": "TargetDown"}"""))
            assertTrue("127.0.0.1:9199" in read(ToolName.LIST_TARGETS, """{"health": ["DOWN"]}"""))
            assertTrue(read(ToolName.LIST_SILENCES).startsWith("<data source=\"list_silences\">"))
        }

    @Test
    fun `finds a metric, its labels and its values, and runs a query with them`() =
        runTest {
            assertTrue("node_load1 (gauge)" in read(ToolName.FIND_METRICS, """{"search": "node_load"}"""))
            assertTrue("\njob\n" in read(ToolName.FIND_METRICS, """{"selector": "node_load1"}"""))
            assertTrue("\nnode\n" in read(ToolName.FIND_METRICS, """{"selector": "node_load1", "label": "job"}"""))

            val graph = read(ToolName.QUERY_METRICS, """{"expression": "node_load1", "from": "now-5m"}""")
            assertTrue(graph, "min=" in graph && "one value each" in graph)
            val table = read(ToolName.QUERY_METRICS, """{"expression": "up{job=\"missing\"}", "kind": "INSTANT"}""")
            assertTrue(table, "Value=0" in table)
        }

    @Test
    fun `reads the lines of a stream and counts them`() =
        runTest {
            assertTrue("\njob\n" in read(ToolName.FIND_LOG_LABELS))

            val lines = read(ToolName.QUERY_LOGS, """{"expression": "{job=\"missing\"}", "from": "now-24h"}""")
            assertTrue(lines, """level=error msg="connection refused" attempt=3""" in lines)
            val count = """sum(count_over_time({job=\"missing\"}[24h]))"""
            val numbers = read(ToolName.QUERY_LOGS, """{"expression": "$count", "kind": "INSTANT"}""")
            assertTrue(numbers, "=4" in numbers)
        }

    @Test
    fun `reads a panel with a value that its variable offers`() =
        runTest {
            assertTrue("uid=dragoneye-node" in read(ToolName.FIND_DASHBOARDS, """{"search": "Node overview"}"""))
            val panels = read(ToolName.FIND_DASHBOARDS, """{"uid": "dragoneye-node"}""")
            val key =
                panels
                    .lines()
                    .single { " Load queries:" in it }
                    .substringAfter("key=")
                    .substringBefore(" ")
            val variables = panels.lines().single { it.startsWith("Variable instance: ") }
            val instance = variables.substringAfter(": ").substringBefore(",")

            val values = read(ToolName.READ_PANEL, panel(key, instance))
            assertTrue(values, "min=" in values)
            val injected = panel(key, instance = """x\"} or up{a=\"b""")
            val refused = toolbox.read(profile, ToolCall(id = "1", name = "read_panel", input = injected))
            assertTrue(refused.content, refused.isError && "does not offer" in refused.content)
        }

    @Test
    fun `reads the annotations`() =
        runTest { assertTrue(read(ToolName.LIST_ANNOTATIONS).startsWith("<data source=\"list_annotations\">")) }

    /** The scenario gives the rows of its query, so the test proves the way of a query that no dashboard has. */
    @Test
    fun `finds a data source and sends a free query to it`() =
        runBlocking {
            val sources = read(ToolName.LIST_DATA_SOURCES, access = Access.FREE_QUERIES)
            assertTrue(sources, "uid=testdata type=grafana-testdata-datasource TestData" in sources)
            assertFalse(sources, "uid=alertmanager" in sources)

            val query = """{"scenarioId": "csv_content", "csvContent": "name,count\nblue,3", "refId": "Z"}"""
            val rows =
                read(
                    tool = ToolName.QUERY_DATA_SOURCE,
                    input = """{"source": "testdata", "query": $query}""",
                    access = Access.FREE_QUERIES,
                )
            assertTrue(rows, "- name=blue, count=3" in rows)

            val metrics = """{"source": "prometheus-b", "query": {"expr": "up{job=\"missing\"}", "instant": true}}"""
            val table = read(ToolName.QUERY_DATA_SOURCE, metrics, Access.FREE_QUERIES)
            assertTrue(table, "job=missing" in table && "Value=0" in table)
        }

    private fun panel(
        key: String,
        instance: String,
    ) = """{"dashboard": "dragoneye-node", "panel": "$key", "variables": {"instance": ["$instance"]}}"""

    private suspend fun read(
        tool: ToolName,
        input: String = "{}",
        access: Access = Access.READ_ONLY,
    ): String {
        val result = toolbox.read(profile, ToolCall(id = "1", name = tool.text, input = input), access)
        assertFalse("$tool $input: ${result.content}", result.isError)
        return result.content
    }
}
