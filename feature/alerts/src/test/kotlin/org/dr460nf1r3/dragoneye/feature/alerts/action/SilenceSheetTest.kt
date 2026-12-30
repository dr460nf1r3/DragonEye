package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

// One hour after the sheet opened, which the picker shows first.
private const val PICKED = "Until 1:00\u202fPM"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SilenceSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<SilenceEnd>()

    @Test
    fun `the time picker opens again for a time that is already chosen`() {
        show()
        compose.onNodeWithText("1 hour").assertIsSelected()
        compose.onNodeWithText("Until a time").performClick()
        compose.onNodeWithText("OK").performClick()

        compose.onNodeWithText("1 hour").assertIsNotSelected()
        compose.onNodeWithText(PICKED).assertIsSelected().performClick()

        compose.onNodeWithText("OK").assertIsDisplayed()
    }

    @Test
    fun `a period after a time is the end`() {
        show()
        compose.onNodeWithText("Until a time").performClick()
        compose.onNodeWithText("OK").performClick()

        compose.onNodeWithText("4 hours").performClick()
        compose.onNodeWithText("Until a time").assertIsNotSelected()
        compose.onNodeWithText("Silence until 4:00\u202fPM").performClick()

        assertEquals(listOf<SilenceEnd>(SilenceEnd.After(SilencePeriod.FOUR_HOURS)), sent)
    }

    private fun show() {
        val choice = SilenceChoice(alerts = ALERTS.take(1), labels = ALERTS[0].labels, matched = 1, openedAt = NOW)
        compose.setContent {
            Themed {
                SilenceForm(
                    choice = choice,
                    zone = ZoneOffset.UTC,
                    onSilence = { end, _ -> sent += end },
                    onEdit = {},
                    onClose = {},
                )
            }
        }
    }
}
