package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/features/templating/dataMacros.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class ValueReferencesTest {
    private val frame =
        Frame(
            refId = "refIdA",
            name = "frameName",
            fields =
                listOf(
                    columnOf("CoolNumber", Column.Numbers(listOf(5.0, 10.0, null)))
                        .copy(labels = mapOf("cluster" to "US", "region" to "west=1")),
                    columnOf("time", Column.Times(listOf(5000, 10_000, 15_000))),
                    columnOf("mount point", Column.Texts(listOf("/", "/a b", "/c"))),
                ),
        )

    @Test
    fun `the value of the cell`() {
        val expected =
            mapOf(
                "\${__value.raw}" to "10",
                "\${__value.numeric}" to "10",
                "\${__value}" to "10%",
                "\${__value.text}" to "10%",
                "\${__value.time}" to "10000",
                "\${__value:percentencode}" to "10%25",
            )

        assertEquals(expected, expected.mapValues { (reference, _) -> titleOf(reference) })
    }

    @Test
    fun `the other values of the row`() {
        val expected =
            mapOf(
                "\${__data.fields[0]}" to "10%",
                "\${__data.fields[0].text}" to "10",
                "\${__data.fields[1].numeric}" to "10000",
                "\${__data.fields[\"CoolNumber\"].text}" to "10",
                "\${__data.fields.CoolNumber}" to "10%",
                "\${__data.fields[\"mount point\"]}" to "/a b",
                "\${__data.fields.gone}" to "",
                "\${__data.name}" to "frameName",
                "\${__data.refId}" to "refIdA",
                "\${__data.fields[0]:percentencode}" to "10%25",
            )

        assertEquals(expected, expected.mapValues { (reference, _) -> titleOf(reference) })
    }

    @Test
    fun `the names of the field and the frame`() {
        val expected =
            mapOf(
                "\${__series.name}" to "frameName",
                "\${__field.name}" to "CoolNumber",
                "\${__field.labels.cluster}" to "US",
                "\${__field.labels.region:percentencode}" to "west%3D1",
                "\${__field.labels}" to """cluster="US", region="west=1"""",
                "\${__field.labels.__values}" to "US, west=1",
                "\${__data.fields[7]}|\${__data.other}|\${__field.other}" to "||",
            )

        assertEquals(expected, expected.mapValues { (reference, _) -> titleOf(reference) })
    }

    @Test
    fun `another name stays, and a missing value is empty`() {
        assertEquals("\${__calc.x} \$job", titleOf("\${__calc.x} \$job"))
        assertEquals("", titleOf("\${__value.raw}", row = 2))
    }

    @Test
    fun `a calculated value has no row`() {
        val expected =
            mapOf(
                "\${__value.raw} \${__value.numeric} \${__value}" to "15 15 15%",
                "<\${__value.time}>" to "<>",
                "\${__data.name}" to "\${__data.name}",
            )

        assertEquals(expected, expected.mapValues { (reference, _) -> titleOf(reference, row = null) })
    }

    @Test
    fun `an address without a server starts at the one of the dashboard`() {
        val base = LinkBase(grafanaUrl = "https://stack.example", uid = "home")
        val link = DataLink(title = "", url = "\${__data.fields[\"address\"]}", base = base)

        val target = targetsOf(link, address = "/d/abc/host").single() as Target.OneDashboard

        assertEquals("abc", target.uid)
    }

    /** The address comes from the server, so another scheme could start any app of the phone. */
    @Test
    fun `a value cannot start another app`() {
        val link = DataLink(title = "", url = "\${__data.fields[\"address\"]}")

        assertEquals(listOf(Target.Refused("tel:1")), targetsOf(link, address = "tel:1"))
        assertEquals(listOf(Target.Browser("https://c.example/x%20y")), targetsOf(link, "https://c.example/x y"))
    }

    private fun titleOf(
        title: String,
        row: Int? = 1,
    ): String = linksOf(DataLink(title = "$title.", url = "https://x.example/"), row).single().title.dropLast(1)

    private fun targetsOf(
        link: DataLink,
        address: String,
    ): List<Target> = linksOf(link, address = address).map { it.target }

    private fun linksOf(
        link: DataLink,
        row: Int? = 1,
        address: String = "",
    ): List<ResolvedLink> {
        val with = frame.copy(fields = frame.fields + columnOf("address", Column.Texts(List(3) { address })))
        val options = FieldOptions(unit = "percent", links = listOf(link))
        val rule = FieldRules.Override(FieldRules.Matcher.ByName("CoolNumber"), options)
        val field = fieldsOf(with, panel = panelOf(overrides = listOf(rule))).first()
        val shown = row?.let(field::shownAt) ?: field.display.show(CellValue.Number(15.0))
        return field.pointAt(row, shown)?.resolvedLinks().orEmpty()
    }
}
