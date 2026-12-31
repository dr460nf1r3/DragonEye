package org.dr460nf1r3.dragoneye.feature.assistant.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.assistant.name
import javax.inject.Inject

@HiltViewModel
internal class AssistantEntryViewModel
    @Inject
    constructor(
        own: OwnProfile,
        settings: AssistantSettings,
    ) : ViewModel() {
        /** Null without a profile, and until the phone has read the settings. */
        val state: StateFlow<AssistantEntry?> =
            own.profile
                .flatMapLatest { profile -> if (profile == null) flowOf(null) else settings.entryOf(profile) }
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, null)
    }

internal fun AssistantSettings.entryOf(profile: Profile): Flow<AssistantEntry> =
    combine(choice(profile.id), connections) { choice, connections ->
        AssistantEntry(profile.name, connections.find { it.id == choice.connection }?.name())
    }
