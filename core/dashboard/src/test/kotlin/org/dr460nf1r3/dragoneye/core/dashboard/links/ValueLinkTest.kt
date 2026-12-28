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
            DataLink(
                title = "Disks of a b",
                url = "https://stack.example/grafana/d/disk?var-site=a%20b&var-disk=\${__value.raw}&from=now-1h&to=now",
            )
        assertEquals(listOf(expected, expected), resolved(link))
    }

    @Test
    fun `an address that is complete stays as it is`() {
        val links = listOf("https://docs.example/a", "\${__data.fields.runbook}").map { DataLink(title = "", url = it) }

        assertEquals(links, links.flatMap { resolved(it).take(1) })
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
