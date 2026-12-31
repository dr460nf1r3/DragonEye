package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext

/** Sends what the user asks. */
internal class Questions(
    private val engine: ChatEngine,
    private val scope: CoroutineScope,
    private val isOffline: () -> Boolean,
    private val contextFor: (Chat?) -> ScreenContext,
) {
    /** It stays in memory, because a saved state is a file without encryption. */
    val draft = TextFieldState()

    fun send() {
        val question = draft.text.toString()
        if (canAsk(question)) {
            draft.clearText()
            ask(question)
        }
    }

    /** The field gets the [question] back if the app refuses to send it. */
    fun ask(question: String) {
        if (!canAsk(question)) return
        engine.ask(question, contextFor(engine.state.value.chat))
        scope.launch {
            val unsent = engine.state.first { !it.isRunning }.unsent
            if (unsent != null && draft.text.isBlank()) draft.setTextAndPlaceCursorAtEnd(unsent)
        }
    }

    private fun canAsk(question: String): Boolean =
        question.isNotBlank() && !isOffline() && !engine.state.value.isRunning
}
