package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val LOCK_SCREEN = "Actions without unlock"
private const val WATCH = "Actions from the watch"

@RunWith(RobolectricTestRunner::class)
class ActionSectionsTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(RuleState(hasWatch = true))

    @Test
    fun `each switch changes only its own actions`() {
        show()
        row(LOCK_SCREEN).assertIsOff().performClick()
        assertEquals(NotificationRules(areLockScreenActionsEnabled = true), state.rules)

        row(WATCH).assertIsOn().performClick()
        assertEquals(
            NotificationRules(areLockScreenActionsEnabled = true, areWatchActionsEnabled = false),
            state.rules,
        )
        row(WATCH).assertIsOff()
    }

    @Test
    fun `the app lock turns the actions off and keeps the choice`() {
        val rules = NotificationRules(areLockScreenActionsEnabled = true)
        state = state.copy(rules = rules, isAppLockEnabled = true)
        show()
        listOf(LOCK_SCREEN, WATCH).forEach { row(it).assertIsNotEnabled().assertIsOff() }
        compose.onAllNodesWithText("Not possible while the app lock is on").assertCountEquals(2)

        state = state.copy(isAppLockEnabled = false)

        listOf(LOCK_SCREEN, WATCH).forEach { row(it).assertIsEnabled().assertIsOn() }
        assertEquals(rules, state.rules)
    }

    @Test
    fun `without a watch there is no setting for it`() {
        state = state.copy(hasWatch = false)
        show()

        compose.onNodeWithText("Watch, for all profiles").assertDoesNotExist()
        compose.onNodeWithText(WATCH).assertDoesNotExist()
    }

    private fun show() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    RuleSections(state = state, onChange = { state = state.copy(rules = it(state.rules)) })
                }
            }
        }
    }

    private fun row(text: String) = compose.onNodeWithText(text).performScrollTo()
}
