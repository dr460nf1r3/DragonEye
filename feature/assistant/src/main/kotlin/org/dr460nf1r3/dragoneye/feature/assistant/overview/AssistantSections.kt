package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

private const val MODEL_ROWS = 3

@Composable
internal fun ModelSection(
    state: AssistantState.On,
    actions: AssistantActions,
) {
    val model = state.model
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.assistant_model), itemGap = ListItemDefaults.SegmentedGap) {
        ListRow(
            onClick = { actions.onEditConnection(model.id) },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = MODEL_ROWS),
            leadingContent = { StatusMark(Severity.OK, contentDescription = null) },
            trailingContent = {
                Icon(painterResource(Common.drawable.ui_edit), stringResource(R.string.assistant_edit))
            },
            supportingContent = {
                val format = if (model.isAnthropic) R.string.assistant_anthropic else R.string.assistant_openai
                Text(stringResource(R.string.assistant_two_parts, model.server, stringResource(format)))
            },
        ) { Text(model.model) }
        ListRow(
            onClick = actions.onTurnOff,
            shapes = ListItemDefaults.segmentedShapes(index = 1, count = MODEL_ROWS),
            supportingContent = { Text(stringResource(R.string.assistant_turn_off_hint)) },
        ) { Text(stringResource(R.string.assistant_turn_off, state.profile)) }
        ListRow(
            onClick = { isDeleting = true },
            shapes = ListItemDefaults.segmentedShapes(index = 2, count = MODEL_ROWS),
            supportingContent = { Text(stringResource(R.string.assistant_delete_hint)) },
        ) { Text(stringResource(R.string.assistant_delete)) }
    }
    if (isDeleting) {
        DeletionDialog(
            title = stringResource(R.string.assistant_delete_question),
            text = stringResource(R.string.assistant_delete_text, model.server),
            onDelete = {
                isDeleting = false
                actions.onDeleteConnection()
            },
            onDismiss = { isDeleting = false },
        )
    }
}

@Composable
internal fun AccessSection(
    access: Access,
    onChoose: (Access) -> Unit,
) {
    val isReadOnly = access == Access.READ_ONLY
    Section(stringResource(R.string.assistant_access)) {
        ConnectedChoice(
            options = Access.entries,
            chosen = access,
            onChoose = onChoose,
            isFilled = true,
            label = {
                stringResource(if (it == Access.READ_ONLY) R.string.assistant_read_only else R.string.assistant_suggest)
            },
        )
        Text(
            text =
                stringResource(
                    if (isReadOnly) R.string.assistant_read_only_hint else R.string.assistant_suggest_hint,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
internal fun PromptSection(
    isEdited: Boolean,
    onEdit: () -> Unit,
) {
    Section(stringResource(R.string.assistant_prompt)) {
        ListRow(
            onClick = onEdit,
            trailingContent = { Icon(painterResource(Common.drawable.ui_edit), contentDescription = null) },
            supportingContent = {
                Text(
                    stringResource(
                        if (isEdited) R.string.assistant_prompt_edited else R.string.assistant_prompt_default,
                    ),
                )
            },
        ) { Text(stringResource(R.string.assistant_instructions)) }
    }
}

@Composable
internal fun ChatSection(
    areKept: Boolean,
    onKeep: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.assistant_chats), itemGap = MaterialTheme.spacing.partGap) {
        SwitchRow(
            name = stringResource(R.string.assistant_keep_chats),
            hint = stringResource(if (areKept) R.string.assistant_keep_chats_on else R.string.assistant_keep_chats_off),
            isOn = areKept,
            onChange = onKeep,
        )
        SecondButton(stringResource(R.string.assistant_delete_chats), onClick = { isDeleting = true })
    }
    if (isDeleting) {
        DeletionDialog(
            title = stringResource(R.string.assistant_delete_chats_question),
            text = stringResource(R.string.assistant_delete_chats_text),
            onDelete = {
                isDeleting = false
                onDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}
