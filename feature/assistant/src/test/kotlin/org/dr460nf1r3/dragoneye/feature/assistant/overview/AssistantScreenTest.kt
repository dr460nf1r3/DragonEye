package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssistantScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val on = AssistantState.On(profile = "Home", model = CLOUD.name())

    @Test
    fun `each deletion asks first`() {
        show(on)

        compose.press("Delete the connection")
        assertEquals(emptyList<String>(), done)
        compose.press("Delete")

        compose.press("Delete all chats")
        compose.press("Cancel")
        compose.press("Delete all chats")
        compose.press("Delete")

        assertEquals(listOf("connection", "chats"), done)
    }

    @Test
    fun `the page says that the chats are gone`() {
        show(on.copy(notice = AssistantNotice.ChatsDeleted))

        compose.onNodeWithText("The chats are deleted").assertExists()
    }

    private fun show(state: AssistantState) {
        val actions =
            AssistantActions(onDeleteConnection = { done += "connection" }, onDeleteChats = { done += "chats" })
        compose.setContent { Themed { AssistantScreen(state, actions) } }
    }
}
