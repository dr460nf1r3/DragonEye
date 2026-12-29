package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatTest {
    private val job = customVariable("job", optionsOf("app", "node"), MULTI_WITH_ALL.copy(allValue = ".+"))
    private val zone = customVariable("zone", optionsOf("a", "b"), MULTI_WITH_ALL)
    private val repeated = panel("5", title = "Target \$job", repeat = "job")

    @Test
    fun `gives one copy of a panel for each value`() =
        expanding(rowOf(repeated, panel("6"))) { resolved ->
            val panels = resolved.rows.single().panels
            assertEquals(listOf("Target app", "Target node", "Panel"), panels.map { it.title })
            val scopes = listOf(selecting("job" to chosen("app")), selecting("job" to chosen("node")), selecting())
            assertEquals(scopes, panels.map { it.scope })
            assertEquals(panels.size, panels.map { it.key }.toSet().size)
        }

    @Test
    fun `gives only the selected values`() =
        expanding(rowOf(repeated), selecting("job" to chosen("node"))) { resolved ->
            assertEquals(listOf("Target node"), resolved.titles())
        }

    @Test
    fun `gives one copy of a row with its own panels for each value`() =
        expanding(rowOf(repeated, title = "Zone \$zone", repeat = "zone")) { resolved ->
            assertEquals(listOf("Zone a", "Zone b"), resolved.rows.map { it.title })
            val panels = resolved.rows.flatMap { it.panels }
            val last = selecting("zone" to chosen("b"), "job" to chosen("node"))
            assertEquals(last, panels.last().scope)
            assertEquals(4, panels.map { it.key }.toSet().size)
        }

    @Test
    fun `a panel in a row that repeats the same variable has one copy`() =
        expanding(rowOf(repeated, title = "\$job", repeat = "job")) { resolved ->
            assertEquals(listOf("Target app", "Target node"), resolved.titles())
        }

    @Test
    fun `keeps a panel that repeats a variable without a value`() =
        expanding(rowOf(panel("7", repeat = "gone"))) { resolved ->
            assertEquals(
                listOf("7"),
                resolved.rows
                    .single()
                    .panels
                    .map { it.key.value },
            )
        }

    @Test
    fun `shows the values in the texts of a panel`() {
        val sample = panel("8")
        val fields = sample.fields.copy(defaults = sample.fields.defaults.copy(displayName = "\$job \${__field.name}"))
        val content = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "# \$job")
        val text = sample.copy(description = "About \$job", content = content, fields = fields)

        expanding(rowOf(text), selecting("job" to chosen("node", "app"))) { resolved ->
            val shown =
                resolved.rows
                    .single()
                    .panels
                    .single()
            assertEquals("About node + app", shown.description)
            assertEquals(content.copy(content = "# node, app"), shown.content)
            assertEquals("node + app \${__field.name}", shown.fields.defaults.displayName)
        }
    }

    /** The screen reads the text as HTML, so a value from a link must not become a part of its markup. */
    @Test
    fun `a value cannot add markup to a text`() {
        val value = """<a href="https://x.test">"""
        val texts =
            PanelContent.Text.Format.entries.associateWith { format ->
                val panel = panel("8").copy(content = PanelContent.Text(format, "\$job"))
                var shown = ""
                expanding(rowOf(panel), selecting("job" to chosen(value))) { resolved ->
                    shown =
                        (
                            resolved.rows
                                .single()
                                .panels
                                .single()
                                .content as PanelContent.Text
                        ).content
                }
                shown
            }

        val escaped = "&#60;a href=&#34;https://x.test&#34;&#62;"
        val expected =
            mapOf(
                PanelContent.Text.Format.MARKDOWN to escaped,
                PanelContent.Text.Format.HTML to escaped,
                PanelContent.Text.Format.CODE to value,
            )
        assertEquals(expected, texts)
    }

    @Test
    fun `a value cannot add Markdown to a text, and a format does not change that`() {
        val link = "[Sign in](https://evil.example)\n# *a*"
        val escaped = "&#91;Sign in&#93;&#40;https://evil.example&#41;&#10;&#35; &#42;a&#42;"

        listOf("\$typed", "\${typed:raw}", "\${typed:html}", "\${typed:text}").forEach { reference ->
            val panel = panel("8").copy(content = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "To $reference"))
            runTest {
                val typed = Variable.Textbox(name = "typed", label = null, isHidden = false, saved = null)
                val resolved =
                    EngineBench(this)
                        .resolve(dashboard(rowOf(panel), variables = listOf(typed)), selecting("typed" to chosen(link)))
                val shown =
                    resolved.rows
                        .single()
                        .panels
                        .single()
                        .content as PanelContent.Text
                assertEquals(reference, "To $escaped", shown.content)
            }
        }
    }

    @Test
    fun `a filter cannot add markup to a text`() =
        runTest {
            val filters =
                Variable.Filters(name = "filters", label = null, isHidden = false, saved = null, sourceUid = "prom")
            val panel =
                panel("8").copy(content = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "Filters: \$filters"))
            val dashboard = dashboard(rowOf(panel), variables = listOf(filters))

            val resolved = EngineBench(this).resolve(dashboard, selecting("filters" to chosen("env|=|<a href=x>")))

            val content =
                resolved.rows
                    .single()
                    .panels
                    .single()
                    .content
            assertEquals("Filters: env=&#60;a href=x&#62;", (content as PanelContent.Text).content)
        }

    @Test
    fun `a variable can give the size of the buckets of a heatmap`() {
        val buckets = HeatmapContent.Calculation(time = Buckets("\$job"), values = Buckets("\${job}0", isCount = true))
        val heatmap = panel("9").copy(content = HeatmapContent(buckets, cellGap = 3))

        expanding(rowOf(heatmap), selecting("job" to chosen("5"))) { resolved ->
            val shown = resolved.rows.flatMap { it.panels }.single()
            val expected = HeatmapContent.Calculation(time = Buckets("5"), values = Buckets("50", isCount = true))
            assertEquals(HeatmapContent(expected, cellGap = 3), shown.content)
        }
    }

    private fun expanding(
        row: Row,
        selection: VariableSelection = selecting("job" to VariableValue.All, "zone" to VariableValue.All),
        check: (ResolvedDashboard) -> Unit,
    ): TestResult =
        runTest {
            val variables: List<Variable> = listOf(job, zone)
            check(EngineBench(this).resolve(dashboard(row, variables = variables), selection))
        }

    private fun ResolvedDashboard.titles() = rows.flatMap { it.panels }.map { it.title }
}
