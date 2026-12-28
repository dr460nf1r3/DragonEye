package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelListsTest {
    @Test
    fun `an alert list gets its texts with the values of the variables`() =
        runTest {
            val bench = EngineBench(this)
            val items = AlertItems(sections = emptyList(), count = 3)
            bench.alerts.answer = Outcome.Success(items)

            val state = bench.show(AlertListContent(name = "Disk \$host", matchers = "host=\$host"))

            assertEquals(items, (state as PanelState.Ready).data.items)
            val request = AlertListContent(name = "Disk alpha", matchers = "host=alpha") to "node"
            assertEquals(listOf(request), bench.alerts.requests)
        }

    @Test
    fun `an alert list that Prometheus does not answer has an error and no rows`() =
        runTest {
            val bench = EngineBench(this)
            bench.alerts.answer = Outcome.Failure(StackError.NotFound)

            assertEquals(PanelState.Failed(StackError.NotFound), bench.show(AlertListContent()))
        }

    private suspend fun EngineBench.show(content: PanelContent): PanelState {
        val variable = Variable.Textbox(name = "host", label = null, isHidden = false, saved = chosen("alpha"))
        val list = panel("list").copy(content = content)
        val resolved = resolve(dashboard(rowOf(list), variables = listOf(variable)))
        return viewer.panels(viewOf(resolved, "list")).last().getValue(PanelKey("list"))
    }
}
