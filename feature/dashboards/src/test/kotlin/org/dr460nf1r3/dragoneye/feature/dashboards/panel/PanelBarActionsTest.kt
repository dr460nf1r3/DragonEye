package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PanelBarActionsTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<FullScreenPanelAction>()
    private val haptics = FeltHaptics()

    @Test
    fun `the refresh leaves its place to the assistant and stays in the menu`() {
        show(description = "Busy time")
        compose.onNodeWithContentDescription("Refresh").assertDoesNotExist()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Refresh").performClick()

        assertEquals(listOf<FullScreenPanelAction>(FullScreenPanelAction.Refresh), actions)
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
    }

    @Test
    fun `the refresh stays in a bar that has space`() {
        show(description = null)

        compose.onNodeWithContentDescription("Refresh").performClick()

        assertEquals(listOf<FullScreenPanelAction>(FullScreenPanelAction.Refresh), actions)
        compose.onNodeWithContentDescription("More").assertDoesNotExist()
    }

    private fun show(description: String?) {
        val panel = OPEN_PANEL.panel.copy(description = description)
        val state = OPEN_PANEL.copy(panel = panel, logs = emptyList())
        compose.setContent {
            Themed(haptics = haptics) {
                CompositionLocalProvider(LocalAssistant provides {}) { Row { PanelBarActions(state, actions::add) } }
            }
        }
    }
}
