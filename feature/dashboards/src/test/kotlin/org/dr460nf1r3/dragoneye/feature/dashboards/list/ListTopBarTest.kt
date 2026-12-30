package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListTopBarTest {
    @get:Rule
    val compose = createComposeRule()

    /** It is the way out of a stack that does not answer. */
    @Test
    fun `the button of the app is there in each state of the list`() {
        var state by mutableStateOf<DashboardListState>(DashboardListState.Loading)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                DashboardListScreen(
                    state = state,
                    search = rememberTextFieldState(),
                    actions = listActions(),
                    menu = BarMenu(text = "Homelab", clickLabel = "Switch", menu = Menu()),
                )
            }
        }

        val states =
            listOf(
                DashboardListState.Loading,
                DashboardListState.Failed(StackError.Unreachable),
                DashboardListState.NoProfile,
                LIST_CONTENT,
            )
        states.forEach { next ->
            state = next
            compose.waitForIdle()
            compose.onNodeWithText("Homelab").assertIsDisplayed()
        }
    }
}
