package org.dr460nf1r3.dragoneye.core.ui.layout

import org.dr460nf1r3.dragoneye.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Test

class BarActionsTest {
    @Test
    fun `a bar has three icons, and the assistant is one of them`() {
        val actions = BarActions(List(4) { action() })

        assertEquals(3, actions.limit(hasBarMenu = false, hasAssistant = false))
        assertEquals(2, actions.limit(hasBarMenu = false, hasAssistant = true))
    }

    @Test
    fun `next to a menu with a name there is one icon`() {
        assertEquals(1, BarActions(List(4) { action() }).limit(hasBarMenu = true, hasAssistant = true))
    }

    @Test
    fun `an action that leaves space is not the third icon`() {
        val last = action(isLeavingSpace = true)

        assertEquals(2, BarActions(listOf(action(), last)).limit(hasBarMenu = false, hasAssistant = false))
        assertEquals(2, BarActions(listOf(action(), action(), last)).limit(hasBarMenu = false, hasAssistant = false))
    }

    @Test
    fun `an action that is not there yet keeps its place`() {
        assertEquals(2, BarActions(listOf(null, action(), action())).limit(hasBarMenu = false, hasAssistant = true))
    }

    @Test
    fun `a bar has a menu only if there is something in it`() {
        val actions = BarActions(listOf(action(), null))

        assertEquals(listOf(true, false), listOf(0, 1).map(actions::hasMenu))
    }

    private fun action(isLeavingSpace: Boolean = false) =
        BarAction.Button(
            label = "Filter",
            icon = R.drawable.ui_filter,
            onClick = {},
            isLeavingSpace = isLeavingSpace,
        )
}
