package org.dr460nf1r3.dragoneye.feature.assistant.chat

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionUndo
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.SuggestionActions
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class ChatScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val draft = TextFieldState()
    private var state by mutableStateOf(ChatScreenState(MODEL))
    private val actions =
        ChatActions(
            onSend = { done += "send" },
            onAsk = { done += it },
            onStop = { done += "stop" },
            onTryAgain = { done += "again" },
            onContinue = { done += "continue" },
            onRemoveContext = { done += "no context" },
            onNew = { done += "new" },
            onOpenChat = { done += "open ${it.value}" },
            onDeleteChat = { done += "delete ${it.value}" },
            onOpen = { done += "$it" },
            onSettings = { done += "settings" },
            suggestions =
                SuggestionActions(
                    onConfirm = { done += "confirm" },
                    onCheck = { done += "check" },
                    onConfirmMany = { done += "confirm many" },
                    onCancelMany = { done += "cancel many" },
                    onDismiss = { done += "dismiss" },
                    onChange = { done += "change" },
                    onUndo = { done += "undo" },
                ),
        )

    @Test
    fun `the button of the field sends a text and stops an answer`() {
        show(ChatScreenState(MODEL))
        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput("Why?")
        compose.onNodeWithContentDescription("Send").performClick()
        state = chatOf(TURN.copy(end = null)).copy(isRunning = true)
        compose.onNodeWithContentDescription("Stop the answer").performClick()

        assertEquals(listOf("send", "stop"), done)
    }

    @Test
    fun `an empty chat asks one of the questions that fit the screen`() {
        show(ChatScreenState(MODEL, screen = CONTEXT, context = CONTEXT))

        compose.press("Do these alerts have one cause?")
        compose.onNodeWithText("Alerts: 5 active").performClick()

        assertEquals(listOf("Do these alerts have one cause?", "no context"), done)
    }

    @Test
    fun `without a network the chat is readable and sends nothing`() {
        show(chatOf().copy(isOffline = true))
        draft.edit { append("Why?") }

        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()
        compose.onNodeWithText("The disk of db1 is full.", substring = true).assertExists()
    }

    @Test
    fun `the line above the answer opens the requests and each one opens its screen`() {
        show(chatOf())
        compose.onNodeWithText("Backups").assertDoesNotExist()

        compose.onNodeWithText("Read 3 sources, 1 failed").performScrollTo().performClick()
        compose.onNodeWithText("Alerts · 5 alerts").assertDoesNotExist()
        compose.onNodeWithText("Logs · 200 log lines, the stack has more").performScrollTo().performClick()

        assertEquals(listOf("${StepTarget.Logs(NO_SPACE, HOUR)}"), done)
        compose.onNodeWithText("Values of a panel · Failed: The panel has no data source.").assertExists()
    }

    /** Nobody confirmed it and it can write, so the user must be able to read all of it. */
    @Test
    fun `a free query is there with its data source and its whole text`() {
        val query = "SELECT " + "name, ".repeat(400) + "id FROM users"
        val step = FREE_QUERY.copy(query = query)
        show(chatOf(TURN.copy(steps = listOf(step))))

        compose.onNodeWithText("Read 1 source").performScrollTo().performClick()

        compose.onNodeWithText(query).assertExists()
        compose.onNodeWithText("Free query · Billing · 7 rows").assertExists()
    }

    /** A code for a terminal can hide a part of the query in another program, but the data source gets it. */
    @Test
    fun `a free query shows its hidden signs`() {
        show(chatOf(TURN.copy(steps = listOf(FREE_QUERY.copy(query = "SELECT 1\u001B[8m\u202E")))))

        compose.onNodeWithText("Read 1 source").performScrollTo().performClick()

        compose.onNodeWithText("""SELECT 1\u001B[8m\u202E""").assertExists()
    }

    @Test
    fun `a copy of the answer is what the user saw`() {
        show(chatOf(TURN.copy(texts = listOf("Run `rm a\u202Eb`"))))

        compose.onNodeWithText("Copy the answer").performScrollTo().performClick()
        compose.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
        assertEquals("""Run `rm a\u202Eb`""", clip?.run { getItemAt(0).text.toString() })
    }

    @Test
    fun `the number of tokens is no button`() {
        show(chatOf())
        compose.onNodeWithContentDescription("More").performClick()

        compose.onNode(hasText("Tokens", substring = true)).assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `the line names the request that runs`() {
        val running = STEPS[1].copy(state = StepState.Running)
        show(
            chatOf(TURN.copy(texts = emptyList(), steps = listOf(STEPS[0], running), end = null))
                .copy(isRunning = true),
        )

        compose.onNodeWithText("Metrics · $FULL_DISK").assertExists()
    }

    @Test
    fun `each button of a suggestion does its own action`() {
        show(chatOf(TURN, suggestion()))

        compose.onNodeWithText("Create silence").performScrollTo().performClick()
        compose.onNodeWithText("Change").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Dismiss the suggestion").performScrollTo().performClick()
        state = chatOf(TURN, suggestion(status = SuggestionStatus.Done(UNDO)))
        compose.onNodeWithText("Undo").performScrollTo().performClick()

        assertEquals(listOf("confirm", "change", "dismiss", "undo"), done)
        compose.onNodeWithText("Create silence").assertDoesNotExist()
    }

    /** A double tap must not confirm many alerts. */
    @Test
    fun `many alerts need another action than the first tap`() {
        show(chatOf(TURN, suggestion(status = SuggestionStatus.NeedsConfirmation(alerts = 60))))

        compose.onNodeWithText("Create silence").assertIsNotEnabled()
        compose.press("Cancel")
        compose.press("Silence")

        assertEquals(listOf("cancel many", "confirm many"), done)
    }

    @Test
    fun `an old suggestion is only checked again`() {
        show(chatOf(TURN, suggestion(checkedAt = NOW - Duration.ofMinutes(15))))

        compose.onNodeWithText("Create silence").assertDoesNotExist()
        compose.onNodeWithText("Check again").performScrollTo().performClick()

        assertEquals(listOf("check"), done)
    }

    @Test
    fun `only the last answer can go on`() {
        val stopped = TURN.copy(end = TurnEnd.Stopped).shown()
        val limited = TURN.copy(end = TurnEnd.LimitReached).shown()
        show(chatOf().copy(turns = listOf(stopped, limited)))

        compose.onNodeWithText("Continue").performScrollTo().performClick()
        compose.onNodeWithText("Try again").assertDoesNotExist()

        assertEquals(listOf("continue"), done)
    }

    @Test
    fun `a failure offers what can solve it`() {
        show(chatOf(TURN.copy(end = TurnEnd.Failed(ModelFailure.KeyRefused))))
        compose.onNodeWithText("Try again").performScrollTo().performClick()
        compose.onNodeWithText("Open settings").performScrollTo().performClick()

        state = chatOf(TURN.copy(end = TurnEnd.Failed(ModelFailure.ConversationTooLong)))
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("New chat").performScrollTo().performClick()

        state = chatOf().copy(problem = ChatProblem.CONNECTION_CHANGED)
        compose.onNodeWithText("New chat").performScrollTo().performClick()

        assertEquals(listOf("again", "settings", "new", "new"), done)
    }

    /** A screen reader would otherwise start again with each piece. */
    @Test
    fun `only the start and the end of an answer are news`() {
        val open = TURN.copy(texts = emptyList(), partial = "The disk", end = null)
        show(chatOf(open).copy(isRunning = true))
        assertEquals(listOf("The assistant answers"), news())

        state = chatOf(open.copy(partial = "The disk of db1")).copy(isRunning = true)
        assertEquals(listOf("The assistant answers"), news())

        state = chatOf()
        assertEquals(listOf("The answer is complete"), news())
    }

    @Test
    fun `a kept chat is opened, and deleted only after a question`() {
        val kept = KeptChat(id = ChatId("old"), title = "Why is db1 slow?", startedAt = NOW, model = "claude")
        show(ChatScreenState(MODEL, kept = listOf(kept)))

        openKeptChats()
        compose.onNodeWithContentDescription("Delete the chat “Why is db1 slow?”").performClick()
        compose.press("Cancel")
        assertEquals(emptyList<String>(), done)
        compose.onNodeWithContentDescription("Delete the chat “Why is db1 slow?”").performClick()
        compose.press("Delete")
        compose.press("Why is db1 slow?")

        assertEquals(listOf("delete old", "open old"), done)
        compose.onNode(hasSetTextAction()).assertIsEnabled()
    }

    @Test
    fun `the list follows an answer unless the user reads above`() {
        val open = TURN.copy(texts = List(20) { "Part $it" }, end = null)
        show(chatOf(open).copy(isRunning = true))
        state = chatOf(open.copy(partial = "New piece")).copy(isRunning = true)
        compose.onNodeWithText("New piece").assertIsDisplayed()

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        state = chatOf(open.copy(partial = "New piece and more")).copy(isRunning = true)

        compose.onNodeWithText(TURN.question).assertIsDisplayed()
    }

    private fun openKeptChats() {
        compose.onNodeWithContentDescription("More").performClick()
        compose.press("Kept chats")
    }

    private fun news(): List<String> =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            .fetchSemanticsNodes()
            .flatMap { it.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } }

    private fun show(first: ChatScreenState) {
        state = first
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    ChatScreen(state = state, draft = draft, actions = actions, onClose = { done += "close" })
                }
            }
        }
    }

    private companion object {
        val UNDO = SuggestionUndo.OfSilence(saved = SilenceId("new"), before = null)
    }
}
