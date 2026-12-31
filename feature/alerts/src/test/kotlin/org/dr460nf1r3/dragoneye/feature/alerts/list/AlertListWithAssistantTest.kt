package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class AlertListWithAssistantTest {
    @get:Rule
    val compose = createComposeRule()

    private val histories = mutableListOf<Fingerprint?>()

    @Test
    fun `the history leaves its place to the assistant and stays in the menu`() {
        show()
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()
        compose.onNodeWithContentDescription("Alert history").assertDoesNotExist()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Alert history").performClick()

        assertEquals(listOf<Fingerprint?>(null), histories)
    }

    @Test
    @Config(qualifiers = GERMAN + "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `all icons are visible in the smallest window with the largest font`() {
        show()

        listOf("Gruppierung und Filter", "Stummschaltungen", "Assistent", "Mehr").forEach {
            compose.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        compose.assertTouchTargets()
    }

    private fun show() {
        val links = AlertLinks(onOpenHistory = { histories += it })
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalAssistant provides {}) {
                    AlertListScreen(listState(), ActionState(), AlertListActions(links = links))
                }
            }
        }
    }
}
