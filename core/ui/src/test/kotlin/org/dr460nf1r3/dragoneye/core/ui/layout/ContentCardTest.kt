package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val CARD = "card"

@RunWith(RobolectricTestRunner::class)
class ContentCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a card without an action does not look like a button to a screen reader`() {
        show { ContentCard(Modifier.testTag(CARD)) { Text("Version 3.16.0") } }

        compose.onNodeWithTag(CARD).assertHasNoClickAction()
    }

    @Test
    fun `a tap opens the card, and a button in it only does its own work`() {
        val calls = mutableListOf<String>()
        show {
            ContentCard(onOpen = { calls += "open" }, modifier = Modifier.testTag(CARD)) {
                Text("Replacement of the disks")
                TextButton(onClick = { calls += "expire" }) { Text("Expire") }
            }
        }

        compose.onNodeWithText("Expire").performClick()
        assertEquals(listOf("expire"), calls)

        compose.onNodeWithText("Replacement of the disks").performClick()
        assertEquals(listOf("expire", "open"), calls)
    }

    @Test
    fun `a card that is not active has quiet text and still opens`() {
        var text = Color.Unspecified
        var quiet = Color.Unspecified
        show {
            quiet = MaterialTheme.colorScheme.onSurfaceVariant
            ContentCard(onOpen = {}, modifier = Modifier.testTag(CARD), isActive = false) {
                text = LocalContentColor.current
                Text("Ended")
            }
        }

        assertEquals(quiet, text)
        compose.onNodeWithTag(CARD).assertHasClickAction()
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { Themed(content = content) }
    }
}
