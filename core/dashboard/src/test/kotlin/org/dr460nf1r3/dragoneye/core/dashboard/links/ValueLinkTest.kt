package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.MOST_SIGNS
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointNames
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ValueLinkTest {
    private val row = PointNames { name, _ -> if (name == "__value") "a é/1" else null }

    @Test
    fun `gets the values of the dashboard and keeps the references to the row`() {
        val link =
            DataLink(
                title = "Disks of \$site",
                url = "/d/disk?var-site=\${site}&var-disk=\${__value.raw}&\${__url_time_range}",
            )

        val shown = resolved(link).map { pointWith(it, row).resolvedLinks().single() }

        assertEquals(listOf("Disks of a b", "Disks of a b"), shown.map { it.title })
        val start = (shown.first().target as Target.OneDashboard).start
        assertEquals(LAST_HOUR, start.window)
        assertEquals(mapOf("site" to chosen("a b"), "disk" to chosen("a é/1")), start.selection.values)
        assertEquals(shown.first(), shown.last())
    }

    /** The value of the row can be a secret that the author does not show, or lead to another page. */
    @Test
    fun `a value of the dashboard cannot refer to the row`() {
        val texts = listOf("\${__value}", "\${__value", "$" + "__value", "[[__value]]")

        texts.forEach { text ->
            val link = DataLink(title = "On \${site}}", url = "https://x.example/?a=\${site:raw}}&b=\${__value}")
            val shown = pointWith(resolved(link, site = text).first()) { _, _ -> "secret" }.resolvedLinks().single()

            assertEquals("On $text}", shown.title)
            val address = "https://x.example/?a=$text}&b=secret"
            val encoded = address.replace("{", newValue = "%7B").replace("}", newValue = "%7D")
            assertEquals(Target.Browser(encoded), shown.target)
        }
    }

    /** An older version of the app put the values into the texts of a kept dashboard. */
    @Test
    fun `a kept link without values of its own gets the ones of the row`() {
        val link = DataLink(title = "Disks of a b", url = "https://x.example/a%20b/\${__value.raw}")

        val shown = pointWith(link, row).resolvedLinks().single()

        assertEquals(ResolvedLink("Disks of a b", Target.Browser("https://x.example/a%20b/a%20%C3%A9/1")), shown)
    }

    @Test
    fun `an address that starts in a value of the row gets the server after it is filled in`() {
        val link = resolved(DataLink(title = "Host", url = "\${__data.fields.path}")).first()
        val paths = listOf("/d/abc/host", "/grafana/d/abc", "?var-host=a", "https://docs.example/a")

        val targets = paths.map { path -> targetOf(link) { name, _ -> path.takeIf { name == "__data" } } }

        assertEquals(listOf("abc", "abc", "node"), targets.take(3).map { (it as Target.OneDashboard).uid })
        assertEquals(Target.Browser("https://docs.example/a"), targets.last())
    }

    @Test
    fun `an address over several lines is one line`() {
        val link = DataLink(title = "Host", url = "https://x.example/a?\nb=1\n&c=2")

        assertEquals(Target.Browser("https://x.example/a?b=1&c=2"), targetOf(link, row))
    }

    @Test
    fun `gets the values of a row, which are encoded in the address`() {
        val link =
            DataLink(title = "Open \${__value}", url = "https://x.example/\${__value}?b=\${__value:percentencode}")

        val filled = pointWith(link, row).resolvedLinks().single()

        val address = "https://x.example/a%20%C3%A9/1?b=a%20%C3%A9%2F1"
        assertEquals(ResolvedLink("Open a é/1", Target.Browser(address)), filled)
    }

    @Test
    fun `a value cannot refer to another one`() {
        val link = DataLink(title = "\${__value}", url = "https://x.example/a")

        val filled = pointWith(link) { name, _ -> if (name == "__value") "\${__data}" else "secret" }.resolvedLinks()

        assertEquals("\${__data}", filled.single().title)
    }

    @Test
    fun `the title is the address if it has none, and a link without both is not there`() {
        val links =
            listOf(DataLink(title = " ", url = "https://x.example/a"), DataLink(title = "", url = "\${__value}"))

        val shown = links.flatMap { link -> pointWith(link) { _, _ -> "" }.resolvedLinks() }

        assertEquals(listOf("https://x.example/a"), shown.map { it.title })
    }

    @Test
    fun `a value in an address has the codes of its signs`() {
        val point = "50% \"a\""

        val expected =
            mapOf(
                "https://wiki.example/x/\${__value}" to Target.Browser("https://wiki.example/x/50%25%20%22a%22"),
                "https://wiki.example/\${__value:raw}" to Target.Refused("https://wiki.example/50% \"a\""),
                "\${__value}" to Target.Refused("50%25%20%22a%22"),
            )
        assertEquals(
            expected,
            expected.mapValues { (url, _) -> targetOf(DataLink(title = "x", url = url)) { _, _ -> point } },
        )
    }

    @Test
    fun `an address in a value keeps its parts`() {
        val address = "https://wiki.example/a?b=c&d=1,2#e"

        assertEquals(Target.Browser(address), targetOf(DataLink(title = "x", url = "\${__value}")) { _, _ -> address })
    }

    /** The address is checked with its values, so a value cannot start another app. */
    @Test
    fun `a value cannot change the kind of the address`() {
        val base = resolved(DataLink(title = "x", url = "/")).first().base

        listOf("\${__value}", "\${__value}//a.example", "intent://\${__value}").forEach { url ->
            val target = targetOf(DataLink(title = "x", url = url, base = base)) { _, _ -> "javascript:alert(1)" }
            assertTrue(url, target is Target.Refused)
        }
    }

    /** The links of a panel can be many, and one point must stay quick. */
    @Test
    fun `the links of the values cannot take the room of the titles`() {
        val value = "x".repeat(1_000)
        val site = customVariable("site", optionsOf(value), saved = VariableValue.Chosen(optionsOf(value)))
        val links = List(1_100) { DataLink(title = "\$site", url = "/d/a") }
        val shown = panel("1", title = "On \$site").copy(fields = FieldRules(FieldOptions(links = links), emptyList()))

        runTest {
            val panel =
                EngineBench(this)
                    .resolve(dashboard(rowOf(shown), variables = listOf(site)))
                    .rows
                    .flatMap { it.panels }
                    .single()

            assertEquals("On $value", panel.title)
            assertTrue(
                panel.fields.defaults.links
                    .orEmpty()
                    .sumOf { link ->
                        link.values.title.values
                            .sumOf { it.length }
                    } in 1..MOST_SIGNS,
            )
        }
    }

    private fun targetOf(
        link: DataLink,
        names: PointNames,
    ): Target = pointWith(link, names).resolvedLinks().single().target

    private fun pointWith(
        link: DataLink,
        names: PointNames,
    ) = DataPoint(text = "", seriesName = "", links = listOf(link), zone = ZoneOffset.UTC, names = names)

    // The link is in the defaults and in an override, because both get the values.
    private fun resolved(
        link: DataLink,
        site: String = "a b",
    ): List<DataLink> {
        val options = FieldOptions(links = listOf(link))
        val fields = FieldRules(options, listOf(FieldRules.Override(FieldRules.Matcher.ByName("disk"), options)))
        val variable = customVariable("site", optionsOf(site), saved = VariableValue.Chosen(optionsOf(site)))
        val result = mutableListOf<DataLink>()
        runTest {
            val outcome =
                EngineBench(this).viewer.resolve(
                    profile = SAMPLE_PROFILE.copy(grafanaUrl = "https://stack.example/grafana"),
                    dashboard = dashboard(rowOf(panel("1").copy(fields = fields)), variables = listOf(variable)),
                    selection = VariableSelection(),
                    window = LAST_HOUR,
                )
            val row = (outcome as Outcome.Success).value.rows.single()
            val shown = row.panels.single().fields
            result += shown.defaults.links.orEmpty() + shown.overrides.flatMap { it.options.links.orEmpty() }
        }
        return result
    }
}
