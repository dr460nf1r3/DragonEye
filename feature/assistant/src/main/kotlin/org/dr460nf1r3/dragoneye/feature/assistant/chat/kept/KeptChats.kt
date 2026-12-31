package org.dr460nf1r3.dragoneye.feature.assistant.chat.kept

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.ui.choice.InfoRow
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.closeOnBack
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.KeptChat
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** The chats that the phone has. A tap opens one, and the button at its end deletes it after a question. */
@Composable
internal fun KeptChats(
    state: ChatScreenState,
    onOpen: (ChatId) -> Unit,
    onDelete: (ChatId) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    closeOnBack(isOpen = true, onClose = onBack)
    ChoicePage(
        title = stringResource(R.string.assistant_chat_kept),
        onClose = onClose,
        modifier = modifier,
        mark = { BackButton(onBack) },
    ) {
        state.error?.let { ErrorCard(error = it, onRetry = null, onSignIn = {}) }
        if (state.kept.isEmpty()) NoChats(state.areChatsKept)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.weight(1f),
        ) {
            itemsIndexed(state.kept, key = { _, chat -> chat.id.value }) { index, chat ->
                KeptChatRow(
                    chat = chat,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = state.kept.size),
                    onOpen = { onOpen(chat.id) },
                    onDelete = { asked = chat.id.value },
                )
            }
        }
    }
    asked?.let { id ->
        DeletionDialog(
            title = stringResource(R.string.assistant_chat_delete_question),
            text = stringResource(R.string.assistant_chat_delete_text),
            onDelete = {
                asked = null
                onDelete(ChatId(id))
            },
            onDismiss = { asked = null },
        )
    }
}

@Composable
private fun NoChats(areKept: Boolean) {
    InfoRow(
        name = stringResource(R.string.assistant_chat_none),
        hint = stringResource(if (areKept) R.string.assistant_chat_none_hint else R.string.assistant_chat_none_off),
    )
}

@Composable
private fun KeptChatRow(
    chat: KeptChat,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val title = visibleStart(chat.title)
    val age = timeText().age(time = chat.startedAt, now = currentMinute(), position = AgePosition.START)
    ListRow(
        onClick = onOpen,
        shapes = shapes,
        supportingContent = { Text(stringResource(R.string.assistant_two_parts, age, visibleName(chat.model))) },
        trailingContent = {
            IconButton(onDelete) {
                Icon(
                    painter = painterResource(Common.drawable.ui_delete),
                    contentDescription = stringResource(R.string.assistant_chat_delete, title),
                )
            }
        },
    ) { Text(title) }
}
