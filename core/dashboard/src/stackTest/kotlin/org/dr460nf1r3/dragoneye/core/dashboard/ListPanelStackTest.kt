package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

private const val DASHBOARD = "dragoneye-lists"

/** The lists of a dashboard get their options and their rows from the real servers. */
class ListPanelStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `an alert list has the rules of Prometheus with their state and labels`() =
        runTest {
            val app = WiredApp()
            val panels = app.openWithToken(profile, DASHBOARD).rows.flatMap { it.panels }
            val content = panels.map { it.content }.filterIsInstance<AlertListContent>().single()
            val items = app.items("Alerts") as AlertItems

            assertEquals(Origin.Source(name = "Prometheus", uid = "prometheus"), content.origin)
            val rows =
                items.sections
                    .single()
                    .rows
                    .associateBy { it.name }
            val states = listOf("AlwaysFiring", "AlwaysPending").map { rows.getValue(it).state }
            assertEquals(listOf(State.FIRING, State.PENDING), states)
            assertEquals(mapOf("severity" to "warning"), rows.getValue("AlwaysFiring").labels)
            assertEquals(null, items.unread)
        }

    private suspend fun WiredApp.items(title: String): PanelItems? {
        val state = statesByTitle(profile, DASHBOARD).getValue(title)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        return state.data.items
    }
}
