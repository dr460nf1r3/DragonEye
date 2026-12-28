package org.dr460nf1r3.dragoneye.core.dashboard.links

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class ValueLinkTest {
    @Test
    fun `gets the values of the dashboard and keeps the references to the row`() {
        val link =
            DataLink(
                title = "Disks of \$site",
                url = "/d/disk?var-site=\${site}&var-disk=\${__value.raw}&\${__url_time_range}",
            )

        val expected =
            "Disks of a b" to
                "https://stack.example/grafana/d/disk?var-site=a%20b&var-disk=\${__value.raw}&from=now-1h&to=now"
        assertEquals(listOf(expected, expected), resolved(link).map { it.withoutValues() })
    }

    @Test
    fun `an address that starts in a value of the row gets the server after it is filled in`() {
        val link = DataLink(title = "Host", url = "\${__data.fields.path}")
        val paths = listOf("/d/abc/host", "/grafana/d/abc", "?var-host=a", "https://docs.example/a")

        val addresses =
            paths.map { path -> resolved(link).first().filledWith { name, _ -> path.takeIf { name == "__data" } }.url }

        val expected =
            listOf(
                "https://stack.example/grafana/d/abc/host",
                "https://stack.example/grafana/d/abc",
                "https://stack.example/grafana/d/node?var-host=a",
                "https://docs.example/a",
            )
        assertEquals(expected, addresses)
    }

    @Test
    fun `an address over several lines is one line`() {
        val link = DataLink(title = "Host", url = "https://x.example/a?\nb=1\n&c=2")

        assertEquals("https://x.example/a?b=1&c=2", link.filledWith { _, _ -> null }.url)
    }

    @Test
    fun `an address that is complete stays as it is`() {
        val addresses = listOf("https://docs.example/a", "\${__data.fields.runbook}")

        val links = addresses.flatMap { resolved(DataLink(title = "", url = it)).take(1) }

        assertEquals(addresses, links.map { it.withoutValues().second })
    }

    @Test
    fun `gets the values of a row, which are encoded in the address`() {
        val link =
            DataLink(
                title = "Open \${__value.text}",
                url = "https://x.example/\${__value.raw}?b=\${__value.raw:percentencode}&c=\$other",
            )

        val filled = link.filledWith { name, path -> if (name == "__value") "${path.orEmpty()} é/1" else null }

        assertEquals("Open text é/1", filled.title)
        assertEquals("https://x.example/raw%20%C3%A9/1?b=raw%20%C3%A9%2F1&c=\$other", filled.url)
    }

    @Test
    fun `a value cannot refer to another one`() {
        val link = DataLink(title = "\${a}", url = "\${a}")

        val filled = link.filledWith { name, _ -> if (name == "a") "\${b}" else "secret" }

        assertEquals("\${b}", filled.title)
    }

    private fun DataLink.withoutValues() = filledWith { _, _ -> null }.run { title to url }

    // The link is in the defaults and in an override, because both get the values.
    private fun resolved(link: DataLink): List<DataLink> {
        val options = FieldOptions(links = listOf(link))
        val fields = FieldRules(options, listOf(FieldRules.Override(FieldRules.Matcher.ByName("disk"), options)))
        val site = customVariable("site", optionsOf("a b"), saved = VariableValue.Chosen(optionsOf("a b")))
        val result = mutableListOf<DataLink>()
        runTest {
            val outcome =
                EngineBench(this).viewer.resolve(
                    profile = SAMPLE_PROFILE.copy(grafanaUrl = "https://stack.example/grafana"),
                    dashboard = dashboard(rowOf(panel("1").copy(fields = fields)), variables = listOf(site)),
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
