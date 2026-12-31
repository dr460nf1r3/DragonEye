package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionUndo
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_DARK)
class ChatScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val running =
        TURN.copy(
            texts = emptyList(),
            steps = listOf(STEPS[0], STEPS[1].copy(state = StepState.Running)),
            end = null,
        )
    private val short = TURN.copy(texts = listOf("**The disk of db1 is full.** A silence can help while you clean it."))

    @Test
    @DocumentationImage
    fun empty() = screen("Chat_empty", ChatScreenState(MODEL, screen = CONTEXT, context = CONTEXT))

    @Test
    fun running() = screen("Chat_running", chatOf(running).copy(isRunning = true))

    @Test
    @DocumentationImage
    fun answer() = screen("Chat_answer", chatOf())

    @Test
    @Config(qualifiers = PHONE)
    fun light() = screen("Chat_light", chatOf())

    @Test
    @DocumentationImage
    fun sources() =
        screen(
            "Chat_sources",
            chatOf(short.copy(steps = STEPS + FREE_QUERY)).copy(model = MODEL.copy(access = Access.FREE_QUERIES)),
        ) {
            compose.press("Read 4 sources, 1 failed")
        }

    @Test
    @DocumentationImage
    fun `open suggestion`() = screen("Chat_suggestion", chatOf(short, suggestion()))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = screen("Chat_german", chatOf(short, suggestion()))

    @Test
    @Config(qualifiers = "w320dp-h1400dp-night-xhdpi", fontScale = 2f)
    fun `large font`() = screen("Chat_large_font", chatOf(short, suggestion()))

    @Test
    fun `many alerts`() =
        screen("Chat_many_alerts", chatOf(short, suggestion(status = SuggestionStatus.NeedsConfirmation(alerts = 60))))

    @Test
    fun result() =
        screen(
            "Chat_result",
            chatOf(short, suggestion(status = SuggestionStatus.Done(SuggestionUndo.OfNewAnnotation(1)))),
        )

    @Test
    fun failed() {
        val failure = ModelFailure.LimitReached(retryAfterSeconds = 120)
        screen("Chat_failed", chatOf(running.copy(steps = STEPS.take(2), end = TurnEnd.Failed(failure))))
    }

    @Test
    fun problem() =
        screen("Chat_problem", chatOf(short).copy(problem = ChatProblem.CONNECTION_CHANGED, isOffline = true))

    @Test
    fun menu() = screen("Chat_menu", chatOf(short)) { openMenu() }

    @Test
    @DocumentationImage
    fun kept() {
        val chats =
            listOf("Do these alerts have one cause?", "Why is db1 slow since the last backup of the database?")
                .mapIndexed { index, title ->
                    KeptChat(
                        id = ChatId("$index"),
                        title = title,
                        startedAt = NOW - Duration.ofHours(index + 1L),
                        model = MODEL.name,
                    )
                }
        screen("Chat_kept", ChatScreenState(MODEL, kept = chats)) {
            openMenu()
            compose.press("Kept chats")
        }
    }

    private fun openMenu() {
        compose.onNodeWithContentDescription("More").performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun screen(
        name: String,
        state: ChatScreenState,
        act: () -> Unit = {},
    ) {
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Box(Modifier.fillMaxSize().padding(top = MaterialTheme.spacing.sheetMargin)) {
                            ChatScreen(state = state, draft = TextFieldState(), actions = ChatActions(), onClose = {})
                        }
                    }
                }
            }
        }
        act()
        compose.windowPicture(name)
    }
}
