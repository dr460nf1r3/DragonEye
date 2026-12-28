package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotWritingTest {
    @Test
    fun `keeps the result of a starred dashboard`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolvedWith("a")

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val range = periodOf(start = START.minusSeconds(3_600), end = START)
            val expected =
                DashboardSnapshot(
                    takenAt = START,
                    resolved = resolved,
                    range = range,
                    panels = mapOf(PanelKey("a") to result(1.0)),
                )
            assertEquals(expected, bench.snapshot())
        }

    /** Without the names, the saved data would look like the result of the panel. */
    @Test
    fun `names the transformations that the saved data does not have`() =
        runTest {
            val bench = benchWithResults()
            bench.transformer.answer = { Outcome.Success(it.copy(unsupportedTransformations = listOf("spatial"))) }
            val changed =
                panel("a")
                    .copy(transformations = listOf(Transformation(id = "spatial", options = JsonObject(emptyMap()))))
            val resolved = bench.resolve(dashboard(rowOf(changed), isStarred = true))

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val expected = result(1.0).copy(unsupportedTransformations = listOf("spatial"))
            assertEquals(mapOf(PanelKey("a") to expected), bench.snapshot()?.panels)
        }

    @Test
    fun `keeps nothing of a dashboard without a star`() =
        runTest {
            val bench = benchWithResults()

            bench.viewer.panels(viewOf(bench.resolvedWith("a", isStarred = false), "a")).last()

            assertNull(bench.snapshot())
        }

    @Test
    fun `a failed refresh does not replace the snapshot`() =
        runTest {
            val bench = benchWithResults()
            val view = viewOf(bench.resolvedWith("a"), "a")
            bench.viewer.panels(view).last()
            val before = bench.snapshot()

            advanceTimeBy(1.minutes)
            bench.panels.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.viewer.panels(view).last()

            assertEquals(before, bench.snapshot())
        }

    @Test
    fun `collects the panels that the user scrolls to`() =
        runTest {
            val snapshot = benchWithResults().snapshotAfterScroll(pause = 1.minutes)

            assertEquals(setOf(PanelKey("a"), PanelKey("b")), snapshot?.run { panels.keys })
            assertEquals(START.plusSeconds(60), snapshot?.takenAt)
        }

    @Test
    fun `does not give an old result the age of a new one`() =
        runTest {
            assertEquals(
                setOf(PanelKey("b")),
                benchWithResults().snapshotAfterScroll(pause = 6.minutes)?.run { panels.keys },
            )
        }

    private suspend fun EngineBench.snapshotAfterScroll(pause: Duration): DashboardSnapshot? {
        val resolved = resolvedWith("a", "b")
        viewer.panels(viewOf(resolved, "a")).last()
        delay(pause)
        viewer.panels(viewOf(resolved, "b")).last()
        return snapshot()
    }

    private fun TestScope.benchWithResults() =
        EngineBench(this).apply { panels.answer = { _: PanelRequest -> Outcome.Success(result(1.0)) } }

    private suspend fun EngineBench.snapshot() = snapshots.read(SAMPLE_PROFILE.id, "node")

    private suspend fun EngineBench.resolvedWith(
        vararg keys: String,
        isStarred: Boolean = true,
    ): ResolvedDashboard = resolve(dashboard(rowOf(*keys.map { panel(it) }.toTypedArray()), isStarred = isStarred))
}
