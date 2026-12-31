package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.annotate
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val EVENT =
    ChartEvent.Annotation(start = NOW, end = null, text = "Old", tags = listOf("a"), color = "red", id = 4)
private val OUTER = SectionKey("outer")
private val CPU = PanelPlace(dashboardUid = "nodes", panel = PanelKey("cpu"))

/** Where the user can change the values of a suggested annotation. */
class PanelPlaceTest {
    @Test
    fun `a new annotation has the place of its panel`() =
        runTest {
            val input = """{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "Deployed"}"""
            val action = AssistantBench(this).annotate(input).action

            assertEquals(CPU, (action as SuggestedAction.CreateAnnotation).place)
        }

    @Test
    fun `a changed annotation has a place only if the app can open its panel`() =
        runTest {
            val places =
                mapOf(
                    EVENT.copy(dashboardUid = "nodes", panelId = 7) to CPU,
                    EVENT.copy(dashboardUid = "nodes", panelId = 8) to null,
                    EVENT.copy(dashboardUid = "nodes") to null,
                    EVENT.copy(dashboardUid = "gone", panelId = 7) to null,
                    EVENT to null,
                )

            places.forEach { (event, place) ->
                val bench = AssistantBench(this)
                bench.annotations.listed = Outcome.Success(listOf(event))
                val input = """{"kind": "CHANGE", "id": 4, "text": "New"}"""
                val action = bench.annotate(input).action
                assertEquals("$event", place, (action as SuggestedAction.ChangeAnnotation).place)
            }
        }

    @Test
    fun `a repeated panel has none, because each copy has its own key`() {
        val plain = dashboard(panel("cpu"))
        val row = plain.rows.single()
        val section = Row(title = "Nodes", isCollapsed = false, repeat = "node", panels = emptyList(), key = OUTER)

        assertEquals(CPU, plain.placeOf(7))
        assertNull(dashboard(panel("cpu").copy(repeat = "node")).placeOf(7))
        assertNull(plain.with(row.copy(repeat = "node")).placeOf(7))
        assertNull(plain.with(section, row.copy(key = SectionKey("inner"), parent = OUTER)).placeOf(7))
    }

    private fun Dashboard.with(vararg rows: Row) = copy(rows = rows.toList())
}
