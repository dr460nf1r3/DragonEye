package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase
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
                "\${__value.text}" to "10",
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
            )

        assertEquals(expected, expected.mapValues { (reference, _) -> titleOf(reference) })
    }

    @Test
    fun `another name stays, and a missing value is empty`() {
        assertEquals("\${__calc.x} \$job", titleOf("\${__calc.x} \$job"))
        assertEquals("", titleOf("\${__value.raw}", row = 2))
    }

    /** The address comes from the server, so another scheme could start any app of the phone. */
    @Test
    fun `only web pages are links`() {
        val addresses =
            listOf("https://a.example/", "HTTP://b.example/", "javascript:alert(1)", "intent://scan", "/d/disk", "")
        val fromValue = listOf(linkTo("\${__data.fields[\"address\"]}"))
        val values = listOf("https://c.example/x y", "tel:1")

        assertEquals(addresses.take(2), linksOf(addresses.map(::linkTo)).mapNotNull { it.address })
        assertEquals(
            listOf("https://c.example/x%20y"),
            values.flatMap { linksOf(fromValue, it) }.mapNotNull { it.address },
        )
    }

    @Test
    fun `a link that cannot open says so, and keeps its title and what it leads to`() {
        val named = DataLink(title = "Call", url = "\${__data.fields[\"address\"]}")

        val refused = linksOf(listOf(named, linkTo("tel:2"), linkTo("")), address = "tel:1")

        val expected =
            listOf(
                ValueLink(title = "Call", url = "tel:1", address = null),
                ValueLink(title = "tel:2", url = "tel:2", address = null),
            )
        assertEquals(expected, refused)
    }

    @Test
    fun `an address without a server starts at the one of the dashboard`() {
        val base = LinkBase(grafanaUrl = "https://stack.example", uid = "home")
        val link = linkTo("\${__data.fields[\"address\"]}").copy(base = base)

        assertEquals("https://stack.example/d/abc/host", linksOf(listOf(link), "/d/abc/host").single().address)
    }

    @Test
    fun `a link without a title has its address`() {
        assertEquals("https://a.example/", linksOf(listOf(linkTo("https://a.example/"))).single().title)
    }

    private fun linkTo(url: String) = DataLink(title = "", url = url)

    private fun titleOf(
        title: String,
        row: Int = 1,
    ): String {
        val link = DataLink(title = "$title.", url = "https://x.example/")
        return linksOf(listOf(link), row = row).single().title.dropLast(1)
    }

    private fun linksOf(
        links: List<DataLink>,
        address: String = "",
        row: Int = 1,
    ): List<ValueLink> {
        val with = frame.copy(fields = frame.fields + columnOf("address", Column.Texts(List(3) { address })))
        val options = FieldOptions(unit = "percent", links = links)
        val rule = FieldRules.Override(FieldRules.Matcher.ByName("CoolNumber"), options)
        val fields = fieldsOf(with, panel = panelOf(overrides = listOf(rule)))
        return fields.first().linksAt(row, fields)
    }
}
