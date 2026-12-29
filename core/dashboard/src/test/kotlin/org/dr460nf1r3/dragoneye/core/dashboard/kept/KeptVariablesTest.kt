package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private val PANEL = PanelKey("a")
private val SECTION = SectionKey("0")

/** The offline copy says what the panels were asked with. */
class KeptVariablesTest {
    private val hosts = customVariable("host", optionsOf("one", "two"))

    @Test
    fun `keeps the mark of a filter that the panel ignores`() =
        runTest {
            val bench = benchWithResults()
            val filters =
                Variable.Filters(
                    name = "filters",
                    label = null,
                    isHidden = false,
                    saved = null,
                    sourceUid = "prom",
                    base = emptyList(),
                    labels = emptyList(),
                    hasGroups = false,
                )
            val source =
                dashboard(rowOf(panel("a", expression = "broken")), variables = listOf(filters), isStarred = true)
            val resolved = bench.resolve(source, selecting("filters" to chosen("job|=|a")))

            bench.viewer.panels(viewOf(resolved, "a")).last()
            bench.writer.flush()

            assertEquals(listOf("A"), bench.snapshot()?.run { panels.getValue(PANEL).unfiltered })
        }

    @Test
    fun `writes nothing while a variable of a section loads`() =
        runTest {
            val bench = benchWithResults()
            val section = rowOf(panel("a")).copy(key = SECTION, variables = listOf(hosts))
            val resolved = bench.resolve(dashboard(section, isStarred = true))
            val loading = resolved.sections.mapValues { (_, own) -> own.map { it.copy(isLoading = true) } }

            val kept =
                listOf(loading, resolved.sections).map { sections ->
                    bench.viewer.panels(viewOf(resolved.copy(sections = sections), "a")).last()
                    bench.writer.flush()
                    bench.snapshot() != null
                }

            assertEquals(listOf(false, true), kept)
        }

    @Test
    fun `the refresh in the background uses the values that the user chose in a section`() =
        runTest {
            val bench = benchWithResults()
            val own = panel("a", expression = "up{host=\"\$host\"}").copy(section = SECTION)
            val source = dashboard(rowOf(own).copy(key = SECTION, variables = listOf(hosts)), isStarred = true)
            bench.catalog.dashboards += source
            val chosen = VariableSelection(sections = mapOf(SECTION to mapOf("host" to chosen("two"))))
            bench.viewer.panels(viewOf(bench.resolve(source, chosen), "a")).last()
            bench.writer.flush()
            bench.panels.requests.clear()

            assertEquals(Outcome.Success(Unit), bench.refresh.refresh(SAMPLE_PROFILE, "node"))

            val asked =
                bench.panels.requests
                    .flatMap { it.targets }
                    .map { it.expression }
            assertEquals(listOf("up{host=\"two\"}"), asked)
        }
}
