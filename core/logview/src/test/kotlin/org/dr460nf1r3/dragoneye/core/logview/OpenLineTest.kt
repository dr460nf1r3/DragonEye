package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OpenLineTest {
    @get:Rule
    val compose = createComposeRule()

    private val first = StableList(listOf(line("first")).withKeys())
    private val second = StableList(listOf(line("second")).withKeys())
    private var lines by mutableStateOf<StableList<KeyedLine>?>(first)
    private lateinit var open: OpenLine
    private val shown get() = compose.runOnIdle { open.line?.text }

    @Test
    fun `the line that the user reads stays when the list loses it`() {
        compose.setContent { open = rememberOpenLine(lines) }
        compose.runOnIdle { open.show(first.single()) }
        assertEquals("first", shown)

        lines = second
        assertEquals("first", shown)
        compose.runOnIdle { open.close() }
        lines = first
        assertEquals(null, shown)
    }

    @Test
    fun `a restored line opens with the first lines, but not by itself in a later list`() {
        val tester = StateRestorationTester(compose)
        tester.setContent { open = rememberOpenLine(lines) }
        compose.runOnIdle { open.show(first.single()) }

        lines = null
        tester.emulateSavedInstanceStateRestore()
        assertEquals(null, shown)
        lines = first
        assertEquals("first", shown)

        lines = second
        tester.emulateSavedInstanceStateRestore()
        assertEquals(null, shown)
        lines = first
        assertEquals(null, shown)
    }
}
