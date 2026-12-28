package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

/** Grafana runs the queries of the variables in the browser, so only Prometheus itself can say what they give. */
class VariableStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    /** No metric has the name `node_load`, but three metrics begin with it. */
    @Test
    fun `finds the labels of all metrics whose name contains the text`() =
        runTest {
            assertEquals(listOf("instance", "job"), optionsOf("label"))
        }

    /** "Today" ends in the future, where an instant query has no samples. */
    @Test
    fun `a query without a function finds the series of a range that ends later`() =
        runTest {
            val today = TimeWindow(from = "now/d", to = "now/d")

            assertEquals(listOf("""up{instance="127.0.0.1:9100",job="node"}"""), optionsOf("series", today))
        }

    /** The real Grafana gives the same two queries and values for `?var-job=gone&var-instance=lost`. */
    @Test
    fun `keeps the values of a link that Prometheus does not know`() =
        runTest {
            val link = mapOf("job" to "gone", "instance" to "lost").mapValues { (_, text) -> valueOf(text) }

            val resolved = app.openWithToken(profile, "dragoneye-browser", selection = VariableSelection(link))

            val variables = resolved.variables.associateBy { it.variable.name }
            assertEquals(link, variables.filterKeys(link::contains).mapValues { (_, variable) -> variable.value })
            assertEquals(emptyList<VariableOption>(), variables.getValue("instance").options)
        }

    private fun valueOf(text: String) = VariableValue.Chosen(listOf(VariableOption(text = text, value = text)))

    private suspend fun optionsOf(
        name: String,
        window: TimeWindow? = null,
    ): List<String> {
        val resolved = app.openWithToken(profile, "dragoneye-browser", window)
        return resolved.variables
            .single { it.variable.name == name }
            .options
            .map { it.value }
    }
}
