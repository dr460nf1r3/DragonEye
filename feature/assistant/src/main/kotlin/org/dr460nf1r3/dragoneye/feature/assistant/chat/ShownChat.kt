package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatState

/** The [state] of the engine with its texts ready to draw. */
internal data class ShownChat(
    val state: ChatState = ChatState(),
    val turns: List<ShownTurn> = emptyList(),
) {
    fun toScreen(
        choice: ChatChoice,
        kept: List<Chat>,
        isOffline: Boolean,
        place: ChatPlace,
    ): ChatScreenState =
        ChatScreenState(
            model = choice.modelOf(state.chat),
            chat = state.chat?.id,
            turns = turns,
            isRunning = state.isRunning,
            problem = state.problem,
            screen = place.screen,
            context = place.contextFor(state.chat),
            isOffline = isOffline,
            tokens = state.chat?.usage,
            kept = kept.map(Chat::toRow),
            areChatsKept = choice.areChatsKept,
        )
}

/** Reads only the texts that are new. A long answer needs time, so do not call it on the main thread. */
internal fun ShownChat.next(state: ChatState): ShownChat =
    ShownChat(
        state = state,
        turns =
            state.chat
                ?.turns
                .orEmpty()
                .mapIndexed { index, turn -> turn.shown(turns.getOrNull(index)) },
    )

private fun Chat.toRow(): KeptChat =
    KeptChat(id = id, title = title, startedAt = startedAt, model = setup.connection.model)
