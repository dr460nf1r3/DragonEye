package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatParts
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatSession

/** The investigation of one alert group of the active profile, and the chat in which the user goes on. */
@HiltViewModel(assistedFactory = InvestigationViewModel.Factory::class)
internal class InvestigationViewModel
    @AssistedInject
    constructor(
        @Assisted private val group: String,
        private val own: OwnProfile,
        private val store: InvestigationStore,
        parts: ChatParts,
        saved: SavedStateHandle,
    ) : ViewModel() {
        val session = ChatSession(parts, viewModelScope)
        private val found: StateFlow<InvestigatedGroup?> =
            groups().scan(null, InvestigatedGroup?::next).stateIn(viewModelScope, SharingStarted.Eagerly, null)

        val page: StateFlow<InvestigationPage> =
            combine(found, session.screen) { found, chat -> found?.toPage(chat) ?: InvestigationPage.Loading }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, InvestigationPage.Loading)

        init {
            viewModelScope.launch {
                combine(found.filterNotNull(), session.chat) { found, chat -> found.contextFor(chat?.id) }
                    .collect(session::look)
            }
            viewModelScope.launch {
                session.opened.restore(saved)
                launch { session.opened.remember(saved) }
                openAnswers()
            }
        }

        private fun groups(): Flow<InvestigatedGroup?> {
            val key = NotificationKey(group)
            return own.profile.flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(null)
                } else {
                    store.state(profile.id).map { InvestigatedGroup(profile, it.groups[key]) }
                }
            }
        }

        // A question of the user is more important than the answer of a new investigation.
        private suspend fun openAnswers() {
            var last: ChatId? = null
            combine(found, session.kept) { found, kept -> found?.investigation?.answeredIn(kept) }
                .filterNotNull()
                .distinctUntilChangedBy(Chat::id)
                .collect { answer ->
                    val open = session.chat.first()
                    val isUnasked = open?.run { id == last && turns.size == 1 } != false
                    if (isUnasked) session.open(answer.id)
                    last = answer.id
                }
        }

        @AssistedFactory
        interface Factory {
            fun create(group: String): InvestigationViewModel
        }
    }
