package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private const val FEED = "https://feed.example.org/news.xml"

class PanelListsTest {
    @Test
    fun `an alert list gets its texts with the values of the variables`() =
        runTest {
            val bench = EngineBench(this)
            val items = AlertItems(sections = emptyList(), count = 3)
            bench.alertLists.answer = Outcome.Success(items)

            val state = bench.show(AlertListContent(name = "Disk \$host", matchers = "host=\$host"))

            assertEquals(items, (state as PanelState.Ready).data.items)
            val request = AlertListContent(name = "Disk alpha", matchers = "host=alpha") to "node"
            assertEquals(listOf(request), bench.alertLists.requests)
        }

    @Test
    fun `an alert list that Prometheus does not answer has an error and no rows`() =
        runTest {
            val bench = EngineBench(this)
            bench.alertLists.answer = Outcome.Failure(StackError.NotFound)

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
    fun `the recent dashboards are the ones that the user can still see, the newest one first`() =
        runTest {
            val bench = EngineBench(this)
            bench.catalog.summaries += listOf(summary("Node", tag = "os"), summary("Disk", tag = "os"))
            listOf("Disk", "Deleted", "Node").forEach { uid ->
                bench.recent.add(SAMPLE_PROFILE, RecentDashboard(uid, bench.clock.instant()))
            }

            val items = bench.dashboards(DashboardListContent(hasStarred = false, hasRecent = true))

            val titles = items.sections.map { section -> section.dashboards?.map { it.title } }
            assertEquals(listOf(listOf("Node", "Disk")), titles)
        }

    @Test
    fun `a link of a dashboard list takes the time and the values with it`() =
        runTest {
            val content = DashboardListContent(hasTime = true, hasVariables = true)

            val items = EngineBench(this).dashboards(content)

            val selection = selecting("host" to chosen("alpha")).copy(fromLink = setOf("host"))
            assertEquals(DashboardStart(LAST_HOUR, selection), items.start)
        }

    @Test
    fun `a news panel is locked until the profile permits the host`() =
        runTest {
            val bench = EngineBench(this)
            bench.feeds.entries = listOf(entry("https://example.org/first"))

            assertEquals(NewsItems("feed.example.org", problem = NewsItems.Problem.LOCKED), bench.news())

            bench.profiles.save(SAMPLE_PROFILE.copy(feedHosts = setOf("feed.example.org")))
            assertEquals(1, bench.news().entries.size)
        }

    @Test
    fun `an entry of a feed links to the browser, to a dashboard or to nothing`() =
        runTest {
            val bench = EngineBench(this)
            bench.profiles.save(SAMPLE_PROFILE.copy(feedHosts = setOf("feed.example.org")))
            val links = listOf("https://example.org/a", "https://grafana.example.org/d/disk/x", "intent://x", "")
            bench.feeds.entries = links.map(::entry)

            val items = bench.news()

            val disk = Target.OneDashboard("disk", DashboardStart())
            assertEquals(listOf(Target.Browser(links.first()), disk, null, null), items.entries.map { it.target })
        }

    @Test
    fun `each copy of a repeated list has the rows and the links of its own value`() =
        runTest {
            val bench = EngineBench(this)
            val hosts = optionsOf("alpha", "beta")
            bench.catalog.summaries += hosts.map { summary("Host ${it.value}", tag = it.value) }
            val content = DashboardListContent(hasSearch = true, tags = listOf("\$host"), hasVariables = true)
            val list = panel("list", repeat = "host").copy(content = content)
            val variable =
                customVariable(name = "host", options = hosts, choice = MULTI, saved = VariableValue.Chosen(hosts))
            val resolved = bench.resolve(dashboard(rowOf(list), variables = listOf(variable)))
            val keys = resolved.rows.flatMap { it.panels }.map { it.key }

            val states = bench.viewer.panels(viewOf(resolved, *keys.map { it.value }.toTypedArray())).last()

            val items = keys.map { itemsOf(states.getValue(it)) }
            val titles = items.map { list -> list.sections.flatMap { it.dashboards.orEmpty() }.map { it.title } }
            assertEquals(listOf(listOf("Host alpha"), listOf("Host beta")), titles)
            assertEquals(hosts.map { chosen(it.value) }, items.map { it.start.selection.values["host"] })
        }

    @Test
    fun `a list has new rows after its variable changed`() =
        runTest {
            val bench = EngineBench(this)
            val variable = customVariable("host", optionsOf("alpha", "beta"))
            val list = panel("list").copy(content = AlertListContent(name = "\$host"))
            val notes = panel("notes").copy(content = AnnotationListContent(tags = listOf("\$host")))
            val source = dashboard(rowOf(list, notes), variables = listOf(variable))

            listOf("alpha", "beta").forEach { host ->
                val resolved = bench.resolve(source, selecting("host" to chosen(host)))
                bench.viewer.panels(viewOf(resolved, "list", "notes")).last()
            }

            assertEquals(listOf("alpha", "beta"), bench.alertLists.requests.map { (content, _) -> content.name })
            assertEquals(listOf(listOf("alpha"), listOf("beta")), bench.annotations.listRequests.map { it.tags })
        }

    private fun entry(link: String) = Feed.Entry(title = "Title", text = "", date = null, link = link)

    private suspend fun EngineBench.dashboards(content: DashboardListContent) = items(content) as DashboardItems

    private suspend fun EngineBench.news() = items(NewsContent(FEED)) as NewsItems

    private suspend fun EngineBench.items(content: PanelContent) =
        checkNotNull((show(content) as PanelState.Ready).data.items)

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

    private fun itemsOf(state: PanelState): DashboardItems {
        check(state is PanelState.Ready) { "The panel has the state $state" }
        return requireNotNull(state.data.items as? DashboardItems)
    }
}
