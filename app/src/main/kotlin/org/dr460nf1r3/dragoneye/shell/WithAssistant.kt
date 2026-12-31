package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.assistant.toContext
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.assistant.chat.WithChat

internal val NO_LINKS = ChatLinks(onOpen = {}, onChange = { _, _ -> }, onSettings = {}, onSignIn = {})

/**
 * The screens in the [content] with the [chat] of their owner. Without [links], the assistant is off: no chat is open,
 * and no top bar has its icon. Only an open chat reads what the current screen shows.
 */
@Composable
internal fun WithAssistant(
    chat: ChatVisibility,
    links: ChatLinks?,
    shown: ShownContent,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isOpen = links != null && chat.isOpen
    val open: () -> Unit = remember(chat) { { chat.isOpen = true } }
    WithChat(
        isOpen = isOpen,
        owner = chat.owner,
        context = if (isOpen) shown.current.toContext() else ScreenContext.Nothing,
        links = links ?: NO_LINKS,
        onClose = { chat.isOpen = false },
        modifier = modifier,
    ) {
        CompositionLocalProvider(LocalAssistant provides open.takeIf { links != null }, content = content)
    }
}
