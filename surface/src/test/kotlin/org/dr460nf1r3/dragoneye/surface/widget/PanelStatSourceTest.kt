package org.dr460nf1r3.dragoneye.surface.widget

import kotlinx.coroutines.test.runTest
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

            val values = (source.read(HOME, HOME_CPU) as Outcome.Success).value

            assertEquals("Load", values.title)
            assertEquals(StatValue(name = "node0", text = "1", meaning = StatValue.Meaning.OK), values.values.first())
            assertEquals(StatValues.MAX_VALUES, values.values.size)
        }

    @Test
    fun `a deleted panel is not found`() =
        runTest { assertEquals(Outcome.Failure(StackError.NotFound), source.read(HOME, HOME_CPU)) }
}
