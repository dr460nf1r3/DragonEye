package org.dr460nf1r3.dragoneye.assistant

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.LocalGrafanaRules
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import java.util.concurrent.ConcurrentLinkedQueue

internal const val ANSWER = "Tap the button."
private const val TEXT = """{"choices":[{"index":0,"delta":{"content":"$ANSWER"},"finish_reason":"stop"}]}"""

internal val START = hasText("Dashboards") and isSelected()
internal val ICON = hasContentDescription("Assistant")
internal val QUESTION = hasSetTextAction() and hasText("Question")

/** The real activity with a Grafana, and with a model server that the user connects in the app. */
open class LocalModelRules : LocalGrafanaRules() {
    private val calls = ConcurrentLinkedQueue<String>()

    internal fun signIn(profile: Profile) {
        app.save(profile)
        app.signIn(profile)
        compose.waitFor(START)
    }

    /** The user does it from the start screen, and the settings of the assistant are then open. */
    internal fun connectModel(profile: Profile) {
        grafana.answer("/v1/chat/completions") { streamOf(calls.poll() ?: TEXT) }
        click(hasContentDescription("Settings"))
        val entry = hasText("Assistant for ${profile.name}")
        compose.waitFor(hasScrollToNodeAction())
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(entry)
        click(entry)
        compose.waitFor(hasText("OpenAI"))
        compose.press("OpenAI")
        type(text = grafana.otherUrl, field = "Address")
        type(text = "small", field = "Model")
        compose.press("Advanced")
        compose.press("Trust user certificates")
        callBeforeAnswer(tool = "connection_check", arguments = "{}")
        compose.press("Check and turn on")
        compose.waitFor(hasText("Turn on"))
        compose.press("Turn on")
        compose.waitFor(hasText("Access"))
    }

    /** The model calls the [tool] with these [arguments] before its next answer. */
    internal fun callBeforeAnswer(
        tool: String,
        arguments: String,
    ) {
        val escaped =
            arguments
                .replace(oldValue = "\\", newValue = "\\\\")
                .replace(oldValue = "\"", newValue = "\\\"")
        val function = """{"name":"$tool","arguments":"$escaped"}"""
        calls +=
            """{"choices":[{"index":0,"delta":{"tool_calls":[{"index":0,"id":"1","type":"function",""" +
            """"function":$function}]},"finish_reason":"tool_calls"}]}"""
    }

    /** Opens the chat and waits for the [answer], which can be below its text. */
    internal fun ask(
        question: String,
        answer: SemanticsMatcher = hasText(ANSWER),
    ) {
        openChat()
        compose.onNode(QUESTION).performTextInput(question)
        click(hasContentDescription("Send"))
        compose.waitFor(answer)
    }

    internal fun openChat() {
        click(ICON)
        compose.waitFor(QUESTION)
    }

    internal fun waitForEndOf(
        sign: SemanticsMatcher,
        problem: String,
    ) = compose.waitFor(problem) { compose.onAllNodes(sign).fetchSemanticsNodes().isEmpty() }

    /** Without a touch, because the sheet can cover the place. */
    internal fun click(sign: SemanticsMatcher) {
        compose.waitFor(sign)
        compose.onNode(sign).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun type(
        text: String,
        field: String,
    ) = compose.onNode(hasSetTextAction() and hasText(field)).performTextInput(text)

    private fun streamOf(event: String) =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "text/event-stream")
            .body(listOf(event, "[DONE]").joinToString("") { "data: $it\n\n" })
            .build()
}
