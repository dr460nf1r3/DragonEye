package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.SuggestionTaps
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

/** The chat of one owner of a profile. An answer goes on while the chat is not on the screen. */
@HiltViewModel
internal class ChatViewModel
    @Inject
    constructor(
        private val chats: ProfileChats,
        network: DeviceNetwork,
        private val threads: CalculationThreads,
        engines: @JvmSuppressWildcards (CoroutineScope) -> ChatEngine,
        saved: SavedStateHandle,
    ) : ViewModel() {
        private val engine = engines(viewModelScope)
        private val place = MutableStateFlow(ChatPlace())

        // Why the last deletion failed.
        private val error = MutableStateFlow<StackError?>(null)
        private val kept = chats.kept.shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

        val questions =
            Questions(
                engine = engine,
                scope = viewModelScope,
                isOffline = { network.link.value.isOffline },
                contextFor = { chat -> place.value.contextFor(chat) },
            )

        val suggestions: SuggestionTaps = engine.suggestions

        val state: StateFlow<ChatScreenState> =
            combine(
                flow = shown(),
                flow2 = chats.choice,
                flow3 = kept,
                flow4 = network.link,
                flow5 = place,
            ) { shown, choice, kept, link, place ->
                shown.toScreen(choice = choice, kept = kept, isOffline = link.isOffline, place = place)
            }.combine(error) { screen, error -> screen.copy(error = error) }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, ChatScreenState())

        init {
            val open = OpenChat(engine, kept)
            viewModelScope.launch { open.remember(saved) }
            viewModelScope.launch { open.closeAfterDeletion() }
            viewModelScope.launch { chats.hasOwner.collect { hasOwner -> if (!hasOwner) forget() } }
        }

        /** The [screen] behind the chat. */
        fun look(screen: ScreenContext) = place.update { it.copy(screen = screen) }

        fun removeContext() = place.update { it.copy(removed = it.screen) }

        fun stop() = engine.stop()

        fun tryAgain() = engine.tryAgain()

        fun continueAnswer() = engine.continueAnswer()

        fun startNew() {
            engine.startNew()
            resetPlace()
        }

        fun open(id: ChatId) {
            viewModelScope.launch {
                kept.first().find { it.id == id }?.let(engine::open)
                resetPlace()
            }
        }

        fun delete(id: ChatId) {
            viewModelScope.launch {
                val deleted = withContext(NonCancellable) { chats.delete(id) }
                if (deleted is Outcome.Success && engine.openId == id) engine.startNew()
                error.value = (deleted as? Outcome.Failure)?.error
            }
        }

        private fun resetPlace() {
            place.update { ChatPlace(it.screen) }
            error.value = null
        }

        private fun forget() {
            startNew()
            questions.draft.clearText()
        }

        // Without the empty start of the scan, which would be on the screen each time the user comes back.
        private fun shown(): Flow<ShownChat> =
            engine.state.scan(ShownChat()) { before, state -> threads.calculate { before.next(state) } }.drop(1)
    }

internal val NetworkLink.isOffline: Boolean
    get() = state == NetworkState.NONE || state == NetworkState.BLOCKED
