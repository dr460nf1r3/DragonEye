package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private fun EngineBench.shownPanels(view: DashboardView): Set<PanelKey> {
    val shown = results.open(view)
    return shown.results.keys
}

@OptIn(ExperimentalCoroutinesApi::class)
class PanelResultsTest {
    @Test
    fun `the results stay in memory only until the end of the session`() =
        runTest {
            ProfileEnd.entries.forEach { end ->
                val bench = benchWithResults()
                val view = viewOf(bench.resolvedWith("a"), "a")
                bench.viewer.panels(view).last()

                bench.results.forget(ProfileId("office"), end)
                assertEquals(setOf(PanelKey("a")), bench.shownPanels(view))
                bench.results.forget(SAMPLE_PROFILE.id, end)
                assertEquals(emptySet<PanelKey>(), bench.shownPanels(view))
            }
        }

    @Test
    fun `a saved result does not show under another value of a variable`() =
        runTest {
            val job = Variable.Textbox(name = "job", label = null, isHidden = false, saved = chosen("node"))
            val panels = rowOf(panel("a", expression = "up{job=\"\$job\"}"), panel("b", expression = "up"))
            val source = dashboard(panels, variables = listOf(job), isStarred = true)
            val bench = benchWithResults()
            bench.catalog.dashboards += source
            bench.viewer.panels(viewOf(bench.resolve(source), "a", "b")).last()
            runCurrent()

            val shown =
                listOf("node", "relay").map { value ->
                    bench.results.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
                    bench.viewer.open(SAMPLE_PROFILE, "node").last()
                    val selection = VariableSelection(mapOf("job" to chosen(value)))
                    bench.shownPanels(viewOf(bench.resolve(source, selection), "a", "b"))
                }

            assertEquals(listOf(setOf(PanelKey("a"), PanelKey("b")), setOf(PanelKey("b"))), shown)
        }
}
