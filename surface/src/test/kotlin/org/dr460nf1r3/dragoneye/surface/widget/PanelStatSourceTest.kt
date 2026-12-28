package org.dr460nf1r3.dragoneye.surface.widget

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.panelOf
import org.dr460nf1r3.dragoneye.surface.readingOf
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelStatSourceTest {
    private val panels = FakePanelReader()
    private val source = PanelStatSource(panels)

    @Test
    fun `stores the shown values and not more than fit`() =
        runTest {
            panels.dashboards["nodes"] = listOf(readingOf(panelOf("7", title = "Load"), 1.0, 2.0, 3.0, 4.0, 5.0))

            val values = checkNotNull((source.read(HOME, HOME_CPU) as Outcome.Success).value)

            assertEquals("Load", values.title)
            assertEquals(StatValue(name = "node0", text = "1", meaning = StatValue.Meaning.OK), values.values.first())
            assertEquals(StatValues.MAX_VALUES, values.values.size)
        }

    @Test
    fun `asks with the values that the user chose for the widget`() =
        runTest {
            panels.dashboards["nodes"] = listOf(readingOf(panelOf("7", title = "Load"), 1.0))
            val selection = VariableSelection(mapOf("host" to VariableValue.All))

            source.read(HOME, HOME_CPU.copy(selection = selection))

            assertEquals(listOf(selection), panels.selections)
        }

    @Test
    fun `a panel with log lines has no values`() =
        runTest {
            panels.dashboards["nodes"] = listOf(readingOf(panelOf("7", title = "Last line"), 1.0))
            panels.refused += PanelKey("7") to Refusal.CONFIDENTIAL

            assertEquals(Outcome.Success(null), source.read(HOME, HOME_CPU))
        }

    @Test
    fun `a deleted panel is not found`() =
        runTest { assertEquals(Outcome.Failure(StackError.NotFound), source.read(HOME, HOME_CPU)) }
}
