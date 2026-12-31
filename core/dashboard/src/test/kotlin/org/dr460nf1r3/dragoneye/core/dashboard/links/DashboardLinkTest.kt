package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Tagged
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Refused
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI_WITH_ALL
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private const val GRAFANA = "https://stack.example/grafana"
private val NOTHING = DashboardStart()

/** The host of the profile and of the links is the same unless a test says otherwise. */
class DashboardLinkTest {
    private val job =
        customVariable(
            name = "job",
            options = optionsOf("node", "a b&c"),
            choice = MULTI_WITH_ALL,
            saved = VariableValue.Chosen(optionsOf("node", "a b&c")),
        )
    private val site =
        customVariable(name = "site", options = optionsOf("home"), choice = MULTI_WITH_ALL, saved = VariableValue.All)
    private val secret =
        Variable.Constant(name = "env", label = null, isHidden = true, saved = VariableValue.Chosen(optionsOf("prod")))

    @Test
    fun `a page of another server opens in the browser with the values in its address`() {
        val expected =
            mapOf(
                "https://docs.example/a?x=\${job:csv}#top" to "https://docs.example/a?x=node%2Ca%20b%26c#top",
                "http://docs.example/\${site:raw}" to "http://docs.example/home",
                "https://docs.example/100%25" to "https://docs.example/100%25",
                "https://docs.example/ü" to "https://docs.example/%C3%BC",
                "https://stack.example/prometheus/" to "https://stack.example/prometheus/",
                "/alerting/list" to "https://stack.example/grafana/alerting/list",
                "/grafana/alerting/list" to "https://stack.example/grafana/alerting/list",
                "https://other.example/grafana/d/node" to "https://other.example/grafana/d/node",
            )

        expected.forEach { (url, address) -> assertEquals(url, Browser(address), target(url)) }
    }

    @Test
    fun `a dashboard of the same Grafana opens in the app`() {
        listOf(
            "/d/disk",
            "/d/disk/a-title-in-the-address",
            "/grafana/d/disk/",
            "https://stack.example/grafana/d/disk?orgId=1",
            "HTTPS://Stack.Example:443/grafana/d/disk?viewPanel=2",
        ).forEach { url -> assertEquals(url, OneDashboard("disk", NOTHING), target(url)) }
    }

    @Test
    fun `a link that leads nowhere is refused with its address`() {
        val broken =
            listOf(
                "javascript:alert(1)",
                "intent://scan",
                "file:///etc/passwd",
                "d/disk",
                "",
                "https://",
                "https://a b/",
            )

        assertEquals(broken.map(::Refused), broken.map(::target))
    }

    @Test
    fun `the other dashboard gets the period and the values`() {
        val link = link(Address("/d/disk"), hasTime = true, hasVariables = true)

        val expected =
            DashboardStart(
                window = LAST_HOUR,
                selection =
                    VariableSelection(
                        mapOf(
                            "job" to VariableValue.Chosen(optionsOf("node", "a b&c")),
                            "site" to VariableValue.Chosen(optionsOf("\$__all")),
                        ),
                        fromLink = setOf("job", "site"),
                    ),
                timeZone = DashboardZone.Device,
            )
        assertEquals(OneDashboard("disk", expected), resolve(link).single().target)
    }

    @Test
    fun `the period and the values can be in the address itself`() {
        val byHand = "/d/disk?from=now-3h&to=now&var-host=a%20b&var-host=c&var-all=All&var-each=\$__all&var-"
        val start =
            DashboardStart(
                window = TimeWindow(from = "now-3h", to = "now"),
                selection =
                    VariableSelection(
                        mapOf(
                            "host" to VariableValue.Chosen(optionsOf("a b", "c")),
                            "all" to VariableValue.Chosen(optionsOf("All")),
                            "each" to VariableValue.Chosen(optionsOf("\$__all")),
                        ),
                        fromLink = setOf("host", "all", "each"),
                    ),
            )
        assertEquals(OneDashboard("disk", start), target(byHand))

        val withMacros = target("/d/disk?\${__url_time_range}&\${__all_variables}") as OneDashboard
        assertEquals(LAST_HOUR, withMacros.start.window)
        assertEquals(setOf("job", "site"), withMacros.start.selection.values.keys)
    }

    /** The name of a variable comes from the server, and it can have each sign. */
    @Test
    fun `each selection comes back from its address, also with another sign in the name`() {
        val selections = listOf(emptyList(), listOf("a"), listOf("a b&c", "100%", "", "ü#?=+"))

        selections.forEach { values ->
            val value = VariableValue.Chosen(optionsOf(*values.toTypedArray()))
            val variable =
                customVariable(
                    name = "100% &b",
                    options = optionsOf(*values.toTypedArray()),
                    choice = MULTI,
                    saved = value,
                )

            val link = link(Address("/d/disk?\${__all_variables}"))
            val target = resolve(link, variables = listOf(variable)).single().target as OneDashboard

            assertEquals(mapOf("100% &b" to value), target.start.selection.values)
        }
    }

    @Test
    fun `a text can have the address of a dashboard whose variable has such a name`() {
        val variable = customVariable("100%", optionsOf("a"), saved = VariableValue.Chosen(optionsOf("a")))
        val link = link(Address("https://docs.example/"), title = "\${__url.params:exclude:from,to,timezone}")

        assertEquals("?var-100%25=a", resolve(link, variables = listOf(variable)).single().title)
    }

    @Test
    fun `a link without a path changes this dashboard`() {
        val values = mapOf("job" to VariableValue.Chosen(optionsOf("x")))
        val start = DashboardStart(selection = VariableSelection(values, fromLink = setOf("job")))

        assertEquals(OneDashboard("node", start), target("?var-job=x"))
    }

    @Test
    fun `the browser gets the period and the values as Grafana writes them`() {
        val links =
            listOf("https://docs.example/", "https://docs.example/?q=1").map { url ->
                link(Address(url), hasTime = true, hasVariables = true)
            }

        val query = "from=now-1h&to=now&timezone=browser&var-job=node&var-job=a%20b%26c&var-site=%24__all"
        val expected = listOf("https://docs.example/?$query", "https://docs.example/?q=1&$query").map(::Browser)
        assertEquals(expected, resolve(*links.toTypedArray()).map { it.target })
    }

    @Test
    fun `a link to tagged dashboards keeps the tags`() {
        val links = listOf(link(Tagged(listOf("os"))), link(Tagged(emptyList()), hasTime = true))

        val expected = listOf(Dashboards(listOf("os"), NOTHING), Dashboards(emptyList(), DashboardStart(LAST_HOUR)))
        assertEquals(expected, resolve(*links.toTypedArray()).map { it.target })
    }

    @Test
    fun `the title has the values, and an empty one shows the address`() {
        val links =
            listOf(
                link(Address("/d/disk"), title = "Disk of \$site"),
                link(Address("https://docs.example/a")),
                link(Tagged(listOf("os", "test"))),
                link(Tagged(emptyList())),
            )

        val expected = listOf("Disk of home", "https://docs.example/a", "os, test", "")
        assertEquals(expected, resolve(*links.toTypedArray()).map { it.title })
    }

    private fun target(url: String): ResolvedLink.Target = resolve(link(Address(url))).single().target

    private fun resolve(
        vararg links: DashboardLink,
        variables: List<Variable> = listOf(job, site, secret),
    ): List<ResolvedLink> {
        val resolved = mutableListOf<ResolvedLink>()
        val source = dashboard(variables = variables).copy(links = links.toList())
        runTest {
            val outcome =
                EngineBench(this).viewer.resolve(
                    profile = SAMPLE_PROFILE.copy(grafanaUrl = GRAFANA),
                    dashboard = source,
                    selection = VariableSelection(),
                    window = LAST_HOUR,
                )
            resolved += (outcome as Outcome.Success).value.links
        }
        return resolved
    }

    private fun link(
        target: DashboardLink.Target,
        title: String = "",
        hasTime: Boolean = false,
        hasVariables: Boolean = false,
    ) = DashboardLink(title = title, target = target, hasTime = hasTime, hasVariables = hasVariables)
}
