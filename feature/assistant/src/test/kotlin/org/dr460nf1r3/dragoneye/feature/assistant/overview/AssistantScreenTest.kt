package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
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
    fun `free queries need a confirmation, and the other two do not`() {
        show(on)

        compose.press("Free queries")
        compose.press("Cancel")
        compose.press("Suggest changes")
        assertEquals(listOf("SUGGEST_CHANGES"), done)

        compose.press("Free queries")
        compose.press("Allow")
        assertEquals(listOf("SUGGEST_CHANGES", "FREE_QUERIES"), done)
    }

    @Test
    fun `the investigations need a confirmation, and have no limits before`() {
        show(on)
        compose.onNodeWithText("All alerts").assertDoesNotExist()

        compose.press("Investigate new alerts")
        compose.onNodeWithText("to api.anthropic.com by itself", substring = true).assertExists()
        compose.press("Cancel")
        assertEquals(emptyList<String>(), done)

        compose.press("Investigate new alerts")
        compose.press("Turn on")
        assertEquals(listOf("true WARNING 5"), done)
    }

    @Test
    fun `the limits change at once, and so does the end`() {
        show(on.copy(investigation = InvestigationChoice(isOn = true)))

        listOf("All alerts", "10", "Investigate new alerts").forEach(compose::press)

        assertEquals(listOf("true OTHER 5", "true WARNING 10", "false WARNING 5"), done)
    }

    @Test
    fun `the section says that an investigation suggests nothing only if that is so`() {
        val hint = "also suggests annotations, acknowledgements and silences"
        val investigating = on.copy(investigation = InvestigationChoice(isOn = true))
        var state by mutableStateOf(investigating.copy(access = Access.READ_ONLY))
        compose.setContent { Themed { AssistantScreen(state, AssistantActions()) } }
        compose.onNodeWithText(hint, substring = true).assertExists()

        val others = listOf(investigating.copy(access = Access.SUGGEST_CHANGES), on.copy(access = Access.READ_ONLY))
        others.forEach { next ->
            state = next
            compose.onNodeWithText(hint, substring = true).assertDoesNotExist()
        }
    }

    @Test
    fun `the page opens the notifications if they are off`() {
        show(on.copy(areNotificationsOn = false))

        compose.press("Open notifications")

        assertEquals(listOf("notifications"), done)
    }

    @Test
    fun `the page says that the chats are gone`() {
        show(on.copy(notice = AssistantNotice.ChatsDeleted))

        compose.onNodeWithText("The chats are deleted").assertExists()
    }

    private fun show(state: AssistantState) {
        val actions =
            AssistantActions(
                onDeleteConnection = { done += "connection" },
                onChooseAccess = { done += it.name },
                onInvestigate = { done += "${it.isOn} ${it.from} ${it.mostInOneHour}" },
                onOpenNotifications = { done += "notifications" },
                onDeleteChats = { done += "chats" },
            )
        compose.setContent { Themed { AssistantScreen(state, actions) } }
    }
}
