package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.ui.address.OpenedInApp
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.core.ui.layout.SidePane
import org.dr460nf1r3.dragoneye.core.ui.theme.WindowWidth

/**
 * The screens of the app in the [content], and the chat above them while [isOpen]. In a wide window the chat is next to
 * them. The [context] is what the current screen shows. The [owner] names the user and the profile, because the chat of
 * one must not be on the screen of another one.
 */
@Composable
fun WithChat(
    isOpen: Boolean,
    owner: String,
    context: ScreenContext,
    links: ChatLinks,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val page = if (isOpen) chatPage(context, links, hiltViewModel(key = owner)) else null
    ChatFrame(page = page, onClose = onClose, modifier = modifier, content = content)
}

/** Shows the chat if the [page] is not null. */
@Composable
internal fun ChatFrame(
    page: ChatPage?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val pane = page?.takeIf { maxWidth >= WindowWidth.Expanded }
        Row {
            val end = WindowInsets.safeDrawing.only(WindowInsetsSides.End)
            Box(if (pane == null) Modifier.weight(1f) else Modifier.weight(1f).consumeWindowInsets(end)) { content() }
            pane?.let { SidePane(WindowInsets.safeDrawing.asPaddingValues()) { ChatWithoutIcon(it, onClose) } }
        }
        if (page != null && pane == null) {
            ChoiceSheet(onDismiss = onClose, opensHalf = true) { close ->
                OpenedInApp(close) { ChatWithoutIcon(page.copy(actions = page.actions.after(close)), close) }
            }
        }
    }
}

@Composable
private fun ChatWithoutIcon(
    page: ChatPage,
    onClose: () -> Unit,
) {
    CompositionLocalProvider(LocalAssistant provides null) {
        ChatScreen(state = page.state, draft = page.draft, actions = page.actions, onClose = onClose)
    }
}

// A sheet would cover the screen that the user opens.
private fun ChatActions.after(close: () -> Unit): ChatActions =
    copy(
        onOpen = { target ->
            close()
            onOpen(target)
        },
        onSettings = {
            close()
            onSettings()
        },
        suggestions =
            suggestions.copy(
                onChange = { suggestion ->
                    close()
                    suggestions.onChange(suggestion)
                },
                onSignIn = {
                    close()
                    suggestions.onSignIn()
                },
            ),
    )
