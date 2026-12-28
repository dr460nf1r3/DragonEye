package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DASHBOARD = "dragoneye-loki-variables"

/** The variables and the ad hoc filters of a Loki on the known lines of `dev/stack/loki-lines.json`. */
class LokiVariableStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `the variables have the options of Loki and select the series`() =
        runTest {
            val resolved = app.openWithToken(profile, DASHBOARD)

            val options =
                resolved.variables.associate { found -> found.variable.name to found.options.map { it.value } }
            assertEquals(listOf("missing", "node"), options["job"])
            assertEquals(listOf("127.0.0.1:9100", "127.0.0.1:9199"), options["instance"])
            assertEquals(listOf("1", "2", "3"), options["attempt"])
            val states = app.statesByTitle(profile, resolved)
            assertEquals(setOf("missing", "node"), states.labels("Per job", name = "job"))
            assertEquals(setOf("3"), states.labels("Per attempt", name = "attempt"))
        }

    @Test
    fun `a value limits the options of the next variable, and a filter is in each query`() =
        runTest {
            val node = selecting("job" to valueOf("node"))
            val resolved = app.openWithToken(profile, DASHBOARD, selection = node)
            assertEquals(
                listOf("127.0.0.1:9100"),
                resolved.variables
                    .single { it.variable.name == "instance" }
                    .options
                    .map { it.value },
            )

            val error = LabelFilter("level", Operator.EQUAL, listOf("error"))
            val filtered = selecting("filters" to VariableValue.Filtered(listOf(error)))
            val states = app.statesByTitle(profile, app.openWithToken(profile, DASHBOARD, selection = filtered))
            assertEquals(setOf("node"), states.labels("Per job", name = "job"))
            assertEquals(emptySet<String>(), states.labels("Per attempt", name = "attempt"))
        }

    @Test
    fun `offers the labels and the values of the streams`() =
        runTest {
            val view = viewOf(profile, app.openWithToken(profile, DASHBOARD))
            val key = VariableKey("filters")

            val labels =
                app.editor
                    .labels(view, key)
                    .expectSuccess()
                    .texts
            assertTrue("$labels", labels.containsAll(listOf("instance", "job", "level", "service_name")))
            assertEquals(
                listOf("missing", "node"),
                app.editor
                    .values(view, key, "job")
                    .expectSuccess()
                    .texts,
            )
        }

    private fun selecting(vararg values: Pair<String, VariableValue>) = VariableSelection(mapOf(*values))
}
