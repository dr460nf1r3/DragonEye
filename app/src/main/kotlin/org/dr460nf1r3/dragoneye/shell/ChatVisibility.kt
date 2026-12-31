package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** If the chat of one [owner] of the screens is open. */
@Stable
internal class ChatVisibility(
    val owner: String,
    isOpen: MutableState<Boolean>,
) {
    var isOpen: Boolean by isOpen
}

/**
 * The chat closes when another owner follows, who has another [number], and when the assistant goes off. The app does
 * not know at its start if the assistant is on, so only the change from on to off counts. Remember it outside of the
 * app lock, so an open chat is there again after the unlock.
 */
@Composable
internal fun rememberChatVisibility(
    number: Int,
    isOn: Boolean,
): ChatVisibility {
    val visibility = rememberSaveable(number) { mutableStateOf(false) }
    if (isOn) DisposableEffect(visibility) { onDispose { visibility.value = false } }
    return remember(visibility) { ChatVisibility(number.toString(), visibility) }
}
