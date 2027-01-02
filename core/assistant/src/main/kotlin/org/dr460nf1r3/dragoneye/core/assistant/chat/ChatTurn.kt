package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.notify.Verdict

/** A question with everything that followed it. */
@Serializable
public data class ChatTurn(
    val question: String,
    /** What the user saw on the screen and sent with the question. */
    val context: ScreenContext = ScreenContext.Nothing,
    /** The parts of the answer that are complete. The model writes one before each round of tools. */
    val texts: List<String> = emptyList(),
    /** The part that arrives now, or that arrived before a stop or a failure. */
    val partial: String = "",
    val steps: List<ToolStep> = emptyList(),
    val suggestions: List<Suggestion> = emptyList(),
    /** Null while the answer runs. */
    val end: TurnEnd? = null,
    /** Only in the first turn of an investigation. */
    val verdict: Verdict? = null,
) {
    val answer: String
        get() = (texts + partial).filter(String::isNotBlank).joinToString("\n\n")
}
