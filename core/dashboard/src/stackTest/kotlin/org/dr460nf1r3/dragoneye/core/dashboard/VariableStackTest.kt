package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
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

    private suspend fun optionsOf(name: String): List<String> {
        val resolved = app.openWithToken(profile, "dragoneye-browser")
        return resolved.variables
            .single { it.variable.name == name }
            .options
            .map { it.value }
    }
}
