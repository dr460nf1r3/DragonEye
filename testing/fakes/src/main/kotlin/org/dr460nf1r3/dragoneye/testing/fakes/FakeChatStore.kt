package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.chat.withSaved
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then

/** The chats of one user, who always has a session. */
class FakeChatStore :
    FakeProfileStates<List<Chat>>(emptyList()),
    ChatStore {
    override fun chats(profile: ProfileId): Flow<List<Chat>> = state(profile)

    override suspend fun save(chat: Chat): Outcome<Unit> = updateState(chat.profile) { it.withSaved(chat) }

    override suspend fun update(
        profile: ProfileId,
        id: ChatId,
        change: (Chat) -> Chat,
    ): Outcome<Chat?> {
        var before: Chat? = null
        val outcome =
            updateState(profile) { all ->
                before = all.find { it.id == id }
                val after = before?.let(change)
                if (after == null || after == before) all else all.withSaved(after)
            }
        return outcome.then { Outcome.Success(before) }
    }

    override suspend fun delete(
        profile: ProfileId,
        id: ChatId,
    ): Outcome<Unit> = updateState(profile) { all -> all.filterNot { it.id == id } }

    override suspend fun deleteAll(profile: ProfileId): Outcome<Unit> = updateState(profile) { emptyList() }
}
