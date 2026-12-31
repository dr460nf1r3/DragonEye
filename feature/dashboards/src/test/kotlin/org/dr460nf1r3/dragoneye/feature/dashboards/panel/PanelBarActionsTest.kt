package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE_CONTENT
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
    private var filters = 0

    @Test
    fun `the refresh leaves its place to the assistant and stays in the menu`() {
        show(OPEN_PANEL.describedAs("Busy time"))
        compose.onNodeWithContentDescription("Refresh").assertDoesNotExist()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Refresh").performClick()

        assertEquals(listOf<FullScreenPanelAction>(FullScreenPanelAction.Refresh), actions)
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
    }

    @Test
    fun `the refresh stays in a bar that has space`() {
        show(OPEN_PANEL.describedAs(null))

        compose.onNodeWithContentDescription("Refresh").performClick()

        assertEquals(listOf<FullScreenPanelAction>(FullScreenPanelAction.Refresh), actions)
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Share").assertIsDisplayed()
        compose.onNodeWithText("Refresh").assertDoesNotExist()
    }

    @Test
    fun `the menu of a table has the refresh and the filter`() {
        show(STORAGE_CONTENT.copy(queries = OPEN_PANEL.queries).describedAs("Used space"))

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Refresh").assertIsDisplayed()
        compose.onNodeWithText("Filter the table").performClick()

        assertEquals(1, filters)
    }

    private fun FullScreenPanelState.Content.describedAs(description: String?) =
        copy(panel = panel.copy(description = description), logs = emptyList())

    private fun show(state: FullScreenPanelState.Content) {
        compose.setContent {
            Themed(haptics = haptics) {
                CompositionLocalProvider(LocalAssistant provides {}) {
                    ScreenTopBar(
                        title = null,
                        actions =
                            panelActions(
                                state = state,
                                onFilter = { filters++ },
                                onShare = {},
                                onAction = { actions += it },
                            ),
                    )
                }
            }
        }
    }
}
