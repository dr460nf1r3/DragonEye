package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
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

    @Test
    fun `a dashboard list searches with the values of the variables`() =
        runTest {
            val bench = EngineBench(this)
            bench.catalog.summaries += summary("Host alpha", tag = "alpha")
            bench.catalog.summaries += summary("Host beta", tag = "alpha")
            bench.catalog.summaries += summary("Host alpha old", tag = "old")
            val content =
                DashboardListContent(hasSearch = true, query = "\$host", tags = listOf("\$host"), hasFolders = false)

            val items = bench.dashboards(content)

            assertEquals(
                listOf(emptyList(), listOf("Host alpha")),
                items.sections.map { section -> section.dashboards?.map { it.title } },
            )
            assertEquals(DashboardStart(), items.start)
        }

    @Test
    fun `a link of a dashboard list takes the time and the values with it`() =
        runTest {
            val content = DashboardListContent(hasTime = true, hasVariables = true)

            val items = EngineBench(this).dashboards(content)

            assertEquals(DashboardStart(LAST_HOUR, selecting("host" to chosen("alpha"))), items.start)
        }

    private suspend fun EngineBench.dashboards(content: DashboardListContent) =
        checkNotNull((show(content) as PanelState.Ready).data.items) as DashboardItems

    private suspend fun EngineBench.show(content: PanelContent): PanelState {
        val variable = Variable.Textbox(name = "host", label = null, isHidden = false, saved = chosen("alpha"))
        val list = panel("list").copy(content = content)
        val resolved = resolve(dashboard(rowOf(list), variables = listOf(variable)))
        return viewer.panels(viewOf(resolved, "list")).last().getValue(PanelKey("list"))
    }

    private fun summary(
        title: String,
        tag: String,
    ) = DashboardSummary(uid = title, title = title, folder = "Linux", tags = listOf(tag), isStarred = false)
}
