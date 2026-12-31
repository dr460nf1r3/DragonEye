package org.dr460nf1r3.dragoneye.feature.assistant.chat

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.feature.assistant.name
import javax.inject.Inject

/** What the phone has for the chats of the active profile. */
internal class ProfileChats
    @Inject
    constructor(
        private val own: OwnProfile,
        settings: AssistantSettings,
        private val store: ChatStore,
    ) {
        /** False without a profile, and for good when another owner follows. */
        val hasOwner: Flow<Boolean> = own.profile.map { it != null }.distinctUntilChanged()

        val kept: Flow<List<Chat>> = ofProfile(emptyList()) { store.chats(it.id) }

        val choice: Flow<ChatChoice> =
            ofProfile(ChatChoice()) { profile ->
                combine(settings.choice(profile.id), settings.connections) { choice, connections ->
                    val connection = connections.find { it.id == choice.connection }?.name()
                    ChatChoice(
                        model = connection?.run { ChatModel(name = model, server = server, access = choice.access) },
                        access = choice.access,
                        areChatsKept = choice.areChatsKept,
                    )
                }
            }

        suspend fun delete(id: ChatId): Outcome<Unit> =
            own.current()?.let { store.delete(it.id, id) } ?: Outcome.Failure(StackError.SignedOut)

        private fun <T> ofProfile(
            none: T,
            values: (Profile) -> Flow<T>,
        ): Flow<T> = own.profile.flatMapLatest { profile -> profile?.let(values) ?: flowOf(none) }
    }
