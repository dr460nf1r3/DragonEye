package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext

/** What is around the conversation, and does not belong to it. */
internal data class ChatPlace(
    val screen: ScreenContext = ScreenContext.Nothing,
    /** The screen whose chip the user removed. */
    val removed: ScreenContext? = null,
)

/** What the next question sends. The model of the [chat] does not need the same screen twice. */
internal fun ChatPlace.contextFor(chat: Chat?): ScreenContext {
    val known = chat?.turns?.lastOrNull { it.context != ScreenContext.Nothing }?.context
    val isRemoved = removed?.identity == screen.identity
    return if (isRemoved || screen == known) ScreenContext.Nothing else screen
}

// The number of the alerts or another period does not bring back a chip that the user removed.
private val ScreenContext.identity: Any
    get() =
        when (this) {
            ScreenContext.Nothing,
            is ScreenContext.Alerts,
            is ScreenContext.Query,
            is ScreenContext.Logs,
            is ScreenContext.Silences,
            -> this::class

            is ScreenContext.OneAlert -> this::class to alert.fingerprint

            is ScreenContext.Investigated -> this::class to alerts.map { it.fingerprint }

            is ScreenContext.OneDashboard -> this::class to uid

            is ScreenContext.Panel -> dashboard.uid to key
        }
