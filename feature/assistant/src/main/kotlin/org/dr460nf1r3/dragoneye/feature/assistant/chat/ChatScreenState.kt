package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Everything that the chat shows, apart from the text in its field. */
@Immutable
internal data class ChatScreenState(
    /** Null while the settings load, and while the assistant is off. */
    val model: ChatModel? = null,
    /** Null before the first question. */
    val chat: ChatId? = null,
    val turns: List<ShownTurn> = emptyList(),
    val isRunning: Boolean = false,
    val problem: ChatProblem? = null,
    /** The screen behind the chat, for the first questions. */
    val screen: ScreenContext = ScreenContext.Nothing,
    /** What the next question sends of the [screen]. */
    val context: ScreenContext = ScreenContext.Nothing,
    val isOffline: Boolean = false,
    val tokens: TokenUsage? = null,
    val kept: List<KeptChat> = emptyList(),
    val areChatsKept: Boolean = true,
    /** Why the last deletion failed. */
    val error: StackError? = null,
) {
    /** Null while an answer runs. */
    val lastEnd: TurnEnd? = turns.lastOrNull()?.run { turn.end }
}
