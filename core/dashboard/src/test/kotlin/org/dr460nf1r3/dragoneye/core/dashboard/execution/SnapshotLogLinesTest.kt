package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EACH_PANEL
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotFormat
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

private const val SECRET = "a line of the user"
private val LINES = logFrame(SECRET to 1)
private val LOKI = target("{job=\"node\"}").copy(loki = LokiOptions(maxLines = 40))

/** A log line is data of the user, and the specification forbids to store one, no matter which panel shows it. */
@RunWith(Parameterized::class)
class SnapshotLogLinesTest(
    type: String,
) {
    private val content = CONTENTS.getValue(type)

    @Test
    fun `never keeps a line of a Loki query`() = assertNotKept(listOf(LOKI, target("up").copy(refId = "B")), LINES)

    /** An expression has its own name, and the query of its lines is hidden. */
    @Test
    fun `never keeps a line that comes out of an expression`() =
        assertNotKept(listOf(LOKI, target("SELECT * FROM A").copy(refId = "B")), LINES.copy(refId = "B"))

    /** The type is not known if the user cannot list the data sources and the dashboard only has a name. */
    @Test
    fun `never keeps a line of a data source without a known type`() =
        assertNotKept(listOf(target("{job=\"x\"}")), LINES)

    @Test
    fun `keeps the numbers of a Loki query, but no panel for lines`() =
        runTest {
            val kept = savedWith(listOf(LOKI), result(1.0)).panels[PanelKey("lines")]

            assertEquals(result(1.0).takeUnless { content is PanelContent.Logs }, kept)
        }

    private fun assertNotKept(
        targets: List<Target>,
        frame: Frame,
    ) = runTest {
        val snapshot = savedWith(targets, PanelData(listOf(frame), errors = emptyMap()))

        assertEquals(mapOf(PanelKey("other") to result(1.0)), snapshot.panels)
        assertFalse(SECRET in SnapshotFormat.encode(snapshot))
    }

    private suspend fun TestScope.savedWith(
        targets: List<Target>,
        answer: PanelData,
    ): DashboardSnapshot {
        val bench = EngineBench(this)
        bench.panels.answer = { request ->
            Outcome.Success(if (request.targets == listOf(OTHER)) result(1.0) else answer)
        }
        val lines = panel("lines").copy(targets = targets, content = content)
        val other = panel("other").copy(targets = listOf(OTHER))
        val resolved = bench.resolve(dashboard(rowOf(lines, other), isStarred = true))

        val shown = bench.viewer.panels(viewOf(resolved, "lines", "other")).last()

        assertTrue("The screen shows the answer", "$answer" in "${shown.getValue(PanelKey("lines"))}")
        return checkNotNull(bench.snapshots.read(SAMPLE_PROFILE.id, "node"))
    }

    companion object {
        private val OTHER = target("other")

        private val CONTENTS = EACH_PANEL.map { it.content }.associateBy { it.javaClass.simpleName }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun types(): Set<String> = CONTENTS.keys
    }
}
