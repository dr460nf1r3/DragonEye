package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

private val VALUES = listOf("""a"b""", "a'b", "a`b", """a\b""", """a\""", "a\nb", """x", "", "") or vector(2) #""")

/** Only the real parsers can say that a value stays a value. */
class HostileValueStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `each value comes back from Prometheus as one label`() =
        runTest {
            VALUES.forEach { value ->
                listOf(
                    $$"""label_replace(vector(1), "x", "$v", "", "")""",
                    $$"""label_replace(vector(1), 'x', '$v', '', '')""",
                    $$"""label_replace(vector(1), "x", "${v}", "", "")""",
                ).forEach { query ->
                    val states =
                        states(dashboard = "dragoneye-filters", title = "Filtered", query = query, value = value)
                    assertComesBack(value, query, states.getValue("Filtered"))
                }
            }
        }

    @Test
    fun `each value comes back from Loki as one label`() =
        runTest {
            VALUES.forEach { value ->
                val query = $$"""sum by (x) (count_over_time({job="node"} | label_format x="$v" [24h]))"""
                val states =
                    states(dashboard = "dragoneye-loki-variables", title = "Per job", query = query, value = value)
                assertComesBack(value, query, states.getValue("Per job"))
            }
        }

    private fun assertComesBack(
        value: String,
        query: String,
        state: PanelState,
    ) {
        val frames = (state as? PanelState.Ready)?.run { data.frames }.orEmpty()
        val found = frames.flatMap { it.fields }.mapNotNullTo(mutableSetOf()) { it.labels["x"] }
        assertEquals("$query with $value gives $state", setOf(value), found)
    }

    private suspend fun states(
        dashboard: String,
        title: String,
        query: String,
        value: String,
    ): Map<String, PanelState> {
        val opened = app.openWithToken(profile, dashboard)
        val panel = opened.panels().first { it.title == title }
        val own = panel.copy(targets = panel.targets.map { it.copy(expression = query) })
        val row = opened.rows.first { panel in it.panels }.copy(panels = listOf(own))
        val variables = listOf(customVariable("v", options = listOf(value)))
        return app.statesByTitle(profile, opened.copy(rows = listOf(row), variables = variables))
    }
}
