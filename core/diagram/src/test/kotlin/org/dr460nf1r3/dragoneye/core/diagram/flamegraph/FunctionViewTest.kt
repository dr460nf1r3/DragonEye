package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FunctionViewTest {
    @get:Rule
    val compose = createComposeRule()

    /** A profile can have so many functions that a sort for each letter stops the keyboard. */
    @Test
    fun `the functions are sorted and searched outside of the main thread`() {
        val background = StandardTestDispatcher()
        val search = TextFieldState()
        val scene = (checkNotNull(diagram(panelOf(FlameGraphContent()), dataOf(shopProfile()))) as Diagram.Flames).scene
        var names: List<String>? = null
        compose.setContent {
            names =
                rememberFunctionView(
                    scene = scene,
                    order = FunctionOrder.NAME,
                    search = search,
                    threads = CalculationThreads(background),
                )?.run {
                    functions.map { it.name }
                }
        }
        val states = mutableListOf(compose.runOnIdle { names?.size })

        fun compute() {
            background.scheduler.advanceUntilIdle()
            states += compose.runOnIdle { names?.size }
        }
        compute()
        search.setTextAndPlaceCursorAtEnd("runtime")
        states += compose.runOnIdle { names?.size }
        compute()

        assertEquals(listOf(null, 13, 13, 6), states)
    }
}
