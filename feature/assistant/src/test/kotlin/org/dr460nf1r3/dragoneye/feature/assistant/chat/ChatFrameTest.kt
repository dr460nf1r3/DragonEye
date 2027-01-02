package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performFirstLinkClick
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.ui.address.AddressHost
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val OWN = "https://grafana.example.org/d/disks"
private const val SOURCES = "Read 3 sources, 1 failed"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class ChatFrameTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private var changed: Pair<SuggestionForm, SuggestedAction>? = null
    private val links =
        ChatLinks(
            onOpen = { done += "open" },
            onChange = { form, action -> changed = form to action },
            onSettings = { done += "settings" },
            onSignIn = { done += "sign in" },
        )
    private var page by mutableStateOf<ChatPage?>(null)

    @Test
    fun `the sheet goes away before a request opens its screen`() {
        show()
        page = pageOf(chatOf(TURN.copy(texts = emptyList())))

        compose.press(SOURCES)
        compose.press(FULL_DISK)

        assertEquals(setOf("open", "closed"), done.toSet())
        compose.onNodeWithText(SOURCES).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = WIDE)
    fun `the pane stays next to the screen that a request opens`() {
        show()
        compose.press("Taps: 0")
        page = pageOf(chatOf(TURN.copy(texts = emptyList())))

        compose.press(SOURCES)
        compose.press(FULL_DISK)

        assertEquals(listOf("open"), done)
        compose.onNodeWithText(SOURCES).assertIsDisplayed()
        compose.onNodeWithText("Taps: 1").assertIsDisplayed()
    }

    @Test
    fun `the sheet goes away for a dashboard that the app opens itself`() {
        tapLink(OWN)

        assertEquals(listOf("closed"), done)
        compose.onNodeWithText("See the page.").assertDoesNotExist()
    }

    @Test
    fun `the sheet stays behind the question for another page`() {
        tapLink("https://example.org/a")

        compose.onNodeWithText("https://example.org/a").assertIsDisplayed()
        compose.onNodeWithText("See the page.").assertExists()
        assertEquals(emptyList<String>(), done)
    }

    @Test
    @Config(qualifiers = WIDE)
    fun `the pane stays next to a dashboard that the app opens itself`() {
        tapLink(OWN)

        assertEquals(emptyList<String>(), done)
        compose.onNodeWithText("See the page.").assertIsDisplayed()
    }

    @Test
    fun `the change of a suggestion opens its form with the values`() =
        runTest {
            val bench = ChatBench()
            val chat = sampleChat()
            bench.settings.choose(chat.profile, AssistantChoice(CLOUD.id))
            bench.chats.save(chat.copy(turns = chat.turns.map { it.copy(suggestions = listOf(suggestion())) }))
            val viewModel = bench.viewModel()
            viewModel.session.open(chat.id)
            compose.setContent {
                Themed { AtTime(NOW) { ChatFrame(chatPage(CONTEXT, links, viewModel), onClose = {}) {} } }
            }

            compose.press("Change")

            assertEquals(SuggestionForm(chat.id, suggestion().id) to SILENCE, changed)
            compose.onNodeWithText("Alerts: 5 active").assertExists()
        }

    private fun pageOf(state: ChatScreenState) =
        ChatPage(state, TextFieldState(), ChatActions(onOpen = links.onOpen, onSettings = links.onSettings))

    private fun tapLink(address: String) {
        show()
        page = pageOf(chatOf(TURN.copy(texts = listOf("See [the page]($address)."))))
        compose.onNodeWithText("See the page.").performFirstLinkClick()
        compose.waitForIdle()
    }

    private fun show() {
        val close = {
            done += "closed"
            page = null
        }
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    AddressHost(onOpenInApp = { it == OWN }) {
                        ChatFrame(page, onClose = close) {
                            var taps by remember { mutableIntStateOf(0) }
                            Box(Modifier.fillMaxSize()) { TextButton(onClick = { taps++ }) { Text("Taps: $taps") } }
                        }
                    }
                }
            }
        }
    }
}
