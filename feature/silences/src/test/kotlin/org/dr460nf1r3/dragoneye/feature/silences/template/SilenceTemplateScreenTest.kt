package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SilenceTemplateScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val haptics = FeltHaptics()
    private var closed = 0

    @Test
    fun `the user names a template and types its duration`() {
        val viewModel = screens.template(SilenceTemplateKey(REBOOT.copy(name = "")))
        compose.setContent {
            Themed(haptics = haptics) {
                SilenceTemplateRoute(
                    key = SilenceTemplateKey(REBOOT),
                    onBack = { closed++ },
                    onSignIn = {},
                    viewModel = viewModel,
                )
            }
        }

        find("Save template").performClick()
        find("Name").assertTextContains("Enter a name for the template")
        find("Name").performTextInput("Backup window")
        find("30 minutes").assertIsDisplayed()
        find("Other duration").performClick()
        text("Number").performTextReplacement("0")
        text("OK").assertIsNotEnabled()
        text("Number").performTextReplacement("2")
        text("Hours").performClick()
        text("OK").performClick()
        find("2 hours").assertIsDisplayed()
        find("Save template").performClick()

        compose.waitForIdle()
        val expected = REBOOT.copy(name = "Backup window", minutes = 120)
        assertEquals(listOf(expected), runBlocking { screens.templates.templates(PROFILE.id).first() })
        assertEquals(1 to listOf(HapticFeedbackType.Confirm), closed to haptics.felt)
    }

    private fun text(text: String) = compose.onNodeWithText(text)

    private fun find(text: String) = text(text).performScrollTo()
}
