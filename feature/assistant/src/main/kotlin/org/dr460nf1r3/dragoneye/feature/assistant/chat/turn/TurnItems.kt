package org.dr460nf1r3.dragoneye.feature.assistant.chat.turn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.model.visibleText
import org.dr460nf1r3.dragoneye.core.ui.label.Pill
import org.dr460nf1r3.dragoneye.core.ui.markdown.FormattedContent
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ShownTurn
import org.dr460nf1r3.dragoneye.feature.assistant.chat.chipText
import org.dr460nf1r3.dragoneye.feature.assistant.chat.source.SourcesLine
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.SuggestionCard

private val LARGEST_QUESTION = 320.dp

/** Each part is an item of its own, because an answer can be longer than several screens. */
internal fun LazyListScope.turnItems(
    index: Int,
    shown: ShownTurn,
    isLast: Boolean,
    state: ChatScreenState,
    actions: ChatActions,
    hasQuestion: Boolean = true,
) {
    val turn = shown.turn
    val isRunning = isLast && state.isRunning
    if (hasQuestion) item("question $index") { QuestionBubble(turn.question, turn.context) }
    if (isRunning || shown.sources.isNotEmpty()) {
        item("sources $index") {
            SourcesLine(shown, isRunning, actions.onOpen)
        }
    }
    itemsIndexed(shown.texts, key = { place, _ -> "text $index $place" }) { _, text ->
        SelectionContainer { FormattedContent(text) { code -> QueryButton(code, shown, actions.onOpen) } }
    }
    items(turn.suggestions, key = { "suggestion ${it.id.value}" }) { SuggestionCard(it, actions.suggestions) }
    turn.end?.let { end ->
        item("end $index") {
            AnswerEnd(answer = turn.answer, end = end, canGoOn = isLast && !state.isRunning, actions = actions)
        }
    }
}

@Composable
private fun QuestionBubble(
    question: String,
    context: ScreenContext,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(spacing.lineGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.widthIn(max = LARGEST_QUESTION),
        ) {
            SelectionContainer(Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.markGap)) {
                Text(visibleText(question), style = MaterialTheme.typography.bodyLarge)
            }
        }
        context.chipText()?.let { Pill(it) }
    }
}
