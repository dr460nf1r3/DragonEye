package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.ui.markdown.FormattedText
import org.dr460nf1r3.dragoneye.core.ui.markdown.formattedText

/** A [turn] whose texts are ready to draw. Its texts can be long, so do not make one on the main thread. */
@Immutable
internal data class ShownTurn(
    val turn: ChatTurn,
    /** The complete texts, and then the one that still arrives. */
    val texts: List<FormattedText>,
) {
    /** The requests to the stack. A suggestion is a card of its own. */
    val sources: List<ToolStep> = turn.steps.filterNot { it.state is StepState.Suggested }
}

/** Reads only the texts that the turn [before] does not have. */
internal fun ChatTurn.shown(before: ShownTurn? = null): ShownTurn {
    if (this == before?.turn) return before
    val known = before?.run { turn.texts.zip(texts) }.orEmpty()
    val complete =
        texts.mapIndexed { index, text ->
            known.getOrNull(index)?.takeIf { (source, _) -> source == text }?.second ?: formattedText(text)
        }
    val open = partial.takeIf { it.isNotBlank() }?.let { formattedText(it, isOpen = end == null) }
    return ShownTurn(this, complete + listOfNotNull(open?.takeUnless { it.isEmpty }))
}
