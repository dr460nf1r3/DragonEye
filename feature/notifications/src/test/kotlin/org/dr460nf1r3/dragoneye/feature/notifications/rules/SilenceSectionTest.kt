package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.SilenceRule
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SilenceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private var rules by mutableStateOf(NotificationRules())

    @Before
    fun show() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    RuleSections(rules = rules, isAppLockEnabled = false, onChange = { rules = it(rules) })
                }
            }
        }
    }

    @Test
    fun `tells only about the own silences, 15 minutes before the end`() {
        row("Tell me before the end").assertIsOn()
        row("15 min").assertIsOn()
        row("Silences of other people").assertIsOff()
    }

    @Test
    fun `the user chooses the time and all silences`() {
        row("1 hour").performClick()
        row("Silences of other people").performClick()

        assertEquals(SilenceRule(leadMinutes = 60, isForAll = true), rules.silences)
        row("1 hour").assertIsOn()
    }

    @Test
    fun `off hides the other settings and keeps them`() {
        row("5 min").performClick()
        row("Tell me before the end").performClick()

        compose.onNodeWithText("5 min").assertDoesNotExist()
        compose.onNodeWithText("Silences of other people").assertDoesNotExist()
        assertEquals(SilenceRule(isOn = false, leadMinutes = 5), rules.silences)
    }

    private fun row(text: String) = compose.onNodeWithText(text).performScrollTo()
}
