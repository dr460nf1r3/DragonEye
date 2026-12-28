package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Refused
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

/** The cases on `__value`, `__data`, `__series` and `__field` are from `dataMacros.test.ts` of Grafana Scenes 9.3.0. */
class PanelLinkTest {
    private val frame =
        Frame(
            refId = "refIdA",
            name = "frameName",
            fields =
                listOf(
                    Field(
                        name = "CoolNumber",
                        labels = mapOf("cluster" to "US", "region" to "west=1"),
                        displayName = null,
                        column = Column.Numbers(listOf(5.0, 10.5)),
                    ),
                    Field(
                        name = "time",
                        labels = emptyMap(),
                        displayName = null,
                        column = Column.Times(listOf(5_000, 10_000)),
                    ),
                ),
        )
    private val cell =
        DataPoint(
            frame = frame,
            column = 0,
            row = 1,
            text = "10.5%",
            seriesName = "US west",
        )

    @Test
    fun `a link of a point has the values of its row`() {
        val expected =
            mapOf(
                "\${__value.raw} \${__value.numeric}" to "10.5 10.5",
                "\${__value} \${__value.text}" to "10.5% 10.5%",
                "\${__value.time}" to "10000",
                "\${__data.fields[1]} \${__data.fields[0]}" to "10000 10.5%",
                "\${__data.fields[0].text} \${__data.fields[\"CoolNumber\"].text}" to "10.5 10.5",
                "\${__data.name} \${__data.refId}" to "frameName refIdA",
                "\${__data.fields[0]:percentencode}" to "10.5%25",
                "\${__series.name}" to "US west",
                "\${__field.name} \${__field.labels.cluster}" to "CoolNumber US",
                "\${__field.labels.region:percentencode}" to "west%3D1",
                "\${__field.labels}" to """cluster="US", region="west=1"""",
                "\${__field.labels.__values}" to "US, west=1",
                "\${__data.fields[7]}|\${__data.other}|\${__field.other}" to "||",
                "\$__value on \$job" to "10.5% on node",
            )

        assertEquals(expected, expected.mapValues { (title, _) -> titleOf(title, cell) })
    }

    @Test
    fun `a calculated value has no row`() {
        val total = cell.copy(row = null, text = "15%", number = 15.0)
        val expected =
            mapOf(
                "\${__value.raw} \${__value.numeric} \${__value}" to "15 15 15%",
                "<\${__value.time}>" to "<>",
                "\${__data.name}" to "\${__data.name}",
            )

        assertEquals(expected, expected.mapValues { (title, _) -> titleOf(title, total) })
    }

    @Test
    fun `a panel link has the values of the dashboard and no values of a point`() {
        val links = listOf(DataLink(title = "Disk of \$job", url = "/d/disk?var-job=\${job}&from=now-3h&to=now"))

        val link = linksOf(links, point = null).single()

        assertEquals("Disk of node", link.title)
        assertEquals("disk", (link.target as ResolvedLink.Target.OneDashboard).uid)
        assertEquals(
            "\${__value}",
            linksOf(listOf(DataLink(title = "\${__value}", url = "/d/disk")), point = null).single().title,
        )
    }

    @Test
    fun `a value in an address has the codes of its signs`() {
        val point = cell.copy(text = "50% \"a\"", links = emptyList())
        val urls = listOf("https://wiki.example/x/\${__value}", "https://wiki.example/\${__value:raw}", "\${__value}")

        val targets = linksOf(urls.map { DataLink(title = "x", url = it) }, point).map { it.target }

        val expected =
            listOf(
                Browser("https://wiki.example/x/50%25%20%22a%22"),
                Refused("https://wiki.example/50% \"a\""),
                Refused("50%25%20%22a%22"),
            )
        assertEquals(expected, targets)
    }

    @Test
    fun `an address in a value keeps its parts`() {
        val point = cell.copy(text = "https://wiki.example/a?b=c&d=1,2#e")

        assertEquals(
            Browser(point.text),
            linksOf(listOf(DataLink(title = "x", url = "\${__value}")), point).single().target,
        )
    }

    /** The address is checked with its values, so a value cannot start another app. */
    @Test
    fun `a value cannot change the kind of the address`() {
        val point = cell.copy(text = "javascript:alert(1)")

        listOf("\${__value}", "\${__value}//a.example", "intent://\${job}").forEach { url ->
            assertEquals(url, listOf(true), linksOf(listOf(DataLink("x", url)), point).map { it.target is Refused })
        }
    }

    private fun titleOf(
        title: String,
        point: DataPoint,
    ): String = linksOf(listOf(DataLink(title, "/d/disk")), point).single().title

    private fun linksOf(
        links: List<DataLink>,
        point: DataPoint?,
    ): List<ResolvedLink> {
        val found = mutableListOf<ResolvedLink>()
        runTest {
            val viewer = EngineBench(this).viewer
            val view = open(viewer, if (point == null) links else emptyList())
            found += viewer.links(view, PanelKey("1"), point?.copy(links = links))
        }
        return found
    }

    private suspend fun open(
        viewer: DashboardViewer,
        links: List<DataLink>,
    ): DashboardView {
        val source =
            dashboard(
                rowOf(panel("1").copy(links = links)),
                variables = listOf(customVariable("job", optionsOf("node"))),
            )
        val resolved =
            viewer.resolve(
                profile = SAMPLE_PROFILE,
                dashboard = source,
                selection = VariableSelection(),
                window = LAST_HOUR,
            ) as Outcome.Success
        return viewOf(resolved.value, "1")
    }
}
