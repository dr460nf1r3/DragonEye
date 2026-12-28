package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The query of each panel gives 21 and is hidden, so all values that appear are results of an expression. */
class ServerExpressionStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `Grafana calculates the expressions of a panel`() =
        runTest {
            assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))

            val expected =
                mapOf(
                    "Math" to mapOf("B" to setOf(42.0)),
                    "Reduce and threshold" to mapOf("B" to setOf(21.0), "C" to setOf(1.0)),
                    "Resample" to mapOf("B" to setOf(21.0)),
                    "Classic condition" to mapOf("B" to setOf(1.0)),
                )
            val states = app.statesByTitle(profile, app.resolved(profile, "dragoneye-expressions"))
            assertEquals(expected, (states - UNKNOWN).mapValues { (_, state) -> valuesOf(state) })
            val error = (states.getValue(UNKNOWN) as PanelState.Failed).error as StackError.QueryFailed
            assertTrue(error.message, "could not find dependent node [Z]" in error.message)
        }

    private fun valuesOf(state: PanelState): Map<String, Set<Double>> {
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyMap<String, String>(), state.data.errors)
        val numbers =
            state.data.frames.flatMap { frame ->
                frame.fields.mapNotNull { it.column as? Column.Numbers }.map {
                    frame.refId to it.values.filterNotNull()
                }
            }
        return numbers.groupBy({ it.first }, { it.second }).mapValues { (_, values) -> values.flatten().toSet() }
    }

    private companion object {
        const val UNKNOWN = "Unknown reference"
    }
}
