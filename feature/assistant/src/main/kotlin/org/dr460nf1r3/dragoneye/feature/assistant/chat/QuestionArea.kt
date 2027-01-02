package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.ui.input.InputAction
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.label.RemovableChip
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

private const val MOST_LINES = 5

/** The end of the page: what the next question sends, to whom, and the field for it. */
@Composable
internal fun QuestionArea(
    state: ChatScreenState,
    draft: TextFieldState,
    actions: ChatActions,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.assistant_chat_question),
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        state.model?.let { ModelLine(it) }
        state.context.chipText()?.let { text ->
            RemovableChip(
                text = text,
                description = stringResource(R.string.assistant_chat_context_remove),
                onRemove = actions.onRemoveContext,
            )
        }
        InputField(
            state = draft,
            label = label,
            isEnabled = !state.isOffline,
            hint = if (state.isOffline) stringResource(R.string.assistant_chat_offline) else null,
            action = if (state.isRunning) stopAction(actions.onStop) else sendAction(state, draft, actions.onSend),
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = MOST_LINES),
        )
    }
}

@Composable
private fun ModelLine(model: ChatModel) {
    Text(
        text =
            stringResource(
                R.string.assistant_chat_model,
                visibleName(model.name),
                visibleName(model.server),
                model.access.text(),
            ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
@ReadOnlyComposable
private fun stopAction(onStop: () -> Unit): InputAction =
    InputAction(
        icon = R.drawable.assistant_stop,
        description = stringResource(R.string.assistant_chat_stop),
        onClick = onStop,
    )

@Composable
@ReadOnlyComposable
private fun sendAction(
    state: ChatScreenState,
    draft: TextFieldState,
    onSend: () -> Unit,
): InputAction =
    InputAction(
        icon = R.drawable.assistant_send,
        description = stringResource(R.string.assistant_chat_send),
        isEnabled = draft.text.isNotBlank() && !state.isOffline,
        onClick = onSend,
    )

@Composable
@ReadOnlyComposable
private fun Access.text(): String =
    when (this) {
        Access.READ_ONLY -> stringResource(R.string.assistant_read_only)
        Access.SUGGEST_CHANGES -> stringResource(R.string.assistant_suggest)
        Access.FREE_QUERIES -> stringResource(R.string.assistant_free)
    }
