package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class PanelLinkTest {
    private val links = listOf(DataLink(title = "Disk of \$job", url = "/d/disk?var-job=\${job}&\${__url_time_range}"))

    @Test
    fun `a panel link has the values of the dashboard and no values of a point`() {
        val link = linksOf(links).own.single()

        assertEquals("Disk of node", link.title)
        assertEquals("disk", (link.target as ResolvedLink.Target.OneDashboard).uid)
        val title = "\${__value}"
        assertEquals(title, linksOf(listOf(DataLink(title = title, url = "/d/disk"))).own.single().title)
    }

    /** The user can zoom one panel, and then its links have another period than the dashboard. */
    @Test
    fun `all links have the time of the view`() {
        val zoomed = linksOf(links, window = TimeWindow(from = "1000", to = "2000"))

        val target = zoomed.own.single().target as ResolvedLink.Target.OneDashboard
        assertEquals(TimeWindow(from = "1000", to = "2000"), target.start.window)
        val fields = zoomed.fields
        val options = listOf(fields.defaults) + fields.overrides.map { it.options }
        val point =
            DataPoint(
                text = "",
                seriesName = "",
                links = options.flatMap { it.links.orEmpty() },
                zone = ZoneOffset.UTC,
                names = { _, _ -> null },
            )
        assertEquals(List(2) { target }, point.resolvedLinks().map { it.target })
    }

    @Test
    fun `the copies of a repeated panel have links with their own values`() =
        runTest {
            val job = customVariable(name = "job", options = optionsOf("node", "api"), choice = MULTI, saved = null)
            val source = panel("1", repeat = "job").copy(links = links)
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(source), variables = listOf(job)))
            val keys = resolved.rows.flatMap { it.panels }.map { it.key }

            val found = keys.map { requireNotNull(bench.viewer.links(viewOf(resolved, it.value), it)) }
            val titles = found.flatMap { links -> links.own.map { it.title } }

            assertEquals(keys.map { "Disk of ${it.value.substringAfter('=', "node")}" }, titles)
        }

    @Test
    fun `a panel that is not there has no links`() =
        runTest {
            val bench = EngineBench(this)
            val view = viewOf(bench.resolve(dashboard(rowOf(panel("1")))), "1")

            assertNull(bench.viewer.links(view, PanelKey("2")))
        }

    private fun linksOf(
        links: List<DataLink>,
        window: TimeWindow = TimeWindow(from = "now-1h", to = "now"),
    ): PanelLinks {
        var found: PanelLinks? = null
        runTest {
            val options = FieldOptions(links = links)
            val rules = FieldRules(options, listOf(FieldRules.Override(FieldRules.Matcher.ByName("disk"), options)))
            val source =
                dashboard(
                    rowOf(panel("1").copy(links = links, fields = rules)),
                    variables = listOf(customVariable("job", optionsOf("node"))),
                )
            val bench = EngineBench(this)
            val view = viewOf(bench.resolve(source), "1").copy(window = window)
            found = bench.viewer.links(view, PanelKey("1"))
        }
        return checkNotNull(found)
    }
}
