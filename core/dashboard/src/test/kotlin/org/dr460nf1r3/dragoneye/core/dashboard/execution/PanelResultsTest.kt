package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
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
}
