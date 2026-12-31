package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Keeps the chats on the device. They have log lines and names of hosts, so they belong to the user of the profile.
 * Another user does not see them. Without a session there is no chat, and a write fails or changes nothing.
 */
public interface ChatStore {
    /** The last saved chat is the first one. */
    public fun chats(profile: ProfileId): Flow<List<Chat>>

    /**
     * Adds the chat to its profile, or replaces the one with the same ID. A profile keeps the last
     * `AssistantLimits.KEPT_CHATS` of them, see [withSaved].
     */
    public suspend fun save(chat: Chat): Outcome<Unit>

    /** Does nothing if there is no such chat. */
    public suspend fun delete(
        profile: ProfileId,
        id: ChatId,
    ): Outcome<Unit>

    public suspend fun deleteAll(profile: ProfileId): Outcome<Unit>
}
