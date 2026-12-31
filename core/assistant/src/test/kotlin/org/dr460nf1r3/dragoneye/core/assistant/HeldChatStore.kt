package org.dr460nf1r3.dragoneye.core.assistant

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChatStore

/** A store whose writes can take their time, as the ones of a file do. */
internal class HeldChatStore(
    private val chats: FakeChatStore = FakeChatStore(),
) : ChatStore by chats {
    var error by chats::error
    var whileSaving: suspend () -> Unit = {}

    override suspend fun save(chat: Chat): Outcome<Unit> {
        whileSaving()
        return chats.save(chat)
    }

    override suspend fun update(
        profile: ProfileId,
        id: ChatId,
        change: (Chat) -> Chat,
    ): Outcome<Chat?> {
        whileSaving()
        return chats.update(profile, id, change)
    }
}
