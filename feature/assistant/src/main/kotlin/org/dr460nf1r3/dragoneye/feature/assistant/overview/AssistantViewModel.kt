package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.assistant.ChatDeletion
import org.dr460nf1r3.dragoneye.feature.assistant.name
import javax.inject.Inject

/** The assistant of the active profile. */
@HiltViewModel
internal class AssistantViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        private val settings: AssistantSettings,
        private val notifications: ShownNotifications,
        private val chats: ChatDeletion,
    ) : ViewModel() {
        private val notice = MutableStateFlow<AssistantNotice?>(null)

        val state: StateFlow<AssistantState> =
            own.profile
                .flatMapLatest { profile -> if (profile == null) flowOf(AssistantState.Loading) else stateOf(profile) }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, AssistantState.Loading)

        fun choose(access: Access) = change { it.copy(access = access) }

        fun keepChats(areKept: Boolean) = change { it.copy(areChatsKept = areKept) }

        fun investigate(choice: InvestigationChoice) = change { it.copy(investigation = choice) }

        /** Reads the permission of Android again. */
        fun refresh() = notifications.refresh()

        /** The connection stays, because another profile can use it. */
        fun turnOff() = change { it.copy(connection = null) }

        fun deleteConnection() {
            val on = state.value as? AssistantState.On ?: return
            write { settings.delete(on.model.id) }
        }

        fun deleteChats() = write(done = AssistantNotice.ChatsDeleted) { profile -> chats.deleteAll(profile.id) }

        fun forgetNotice() {
            notice.value = null
        }

        private fun stateOf(profile: Profile): Flow<AssistantState> =
            combine(
                flow = settings.choice(profile.id),
                flow2 = settings.connections,
                flow3 = notifications.areOn(profile.id),
                flow4 = notice,
            ) { choice, connections, areNotificationsOn, notice ->
                val connection = connections.find { it.id == choice.connection }
                if (connection == null) {
                    AssistantState.Off
                } else {
                    choice.toState(profile, connection).copy(areNotificationsOn = areNotificationsOn, notice = notice)
                }
            }

        private fun change(change: (AssistantChoice) -> AssistantChoice) =
            write { profile -> settings.update(profile.id, change) }

        // The user can leave the page at once, and the app must still do what they chose.
        private fun write(
            done: AssistantNotice? = null,
            action: suspend (Profile) -> Outcome<Unit>,
        ) {
            viewModelScope.launch {
                own.current()?.let { profile ->
                    val written = withContext(NonCancellable) { action(profile) }
                    notice.value = if (written is Outcome.Failure) AssistantNotice.Failed(written.error) else done
                }
            }
        }
    }

internal fun AssistantChoice.toState(
    profile: Profile,
    connection: ModelConnection,
): AssistantState.On =
    AssistantState.On(
        profile = profile.name,
        model = connection.name(),
        access = access,
        isPromptEdited = prompt != null,
        areChatsKept = areChatsKept,
        investigation = investigation,
    )
