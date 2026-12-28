package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.feed.ProfileFeed
import java.time.Clock
import javax.inject.Inject

/** Reads the stack each time that the user comes to the screen, because an old state helps nobody. */
@HiltViewModel
internal class StackHealthViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        source: StackHealthSource,
        network: DeviceNetwork,
        clock: Clock,
    ) : ViewModel() {
        private val feed =
            ProfileFeed(profiles, network, clock) { Outcome.Success(ProfileHealth(it.name, source.read(it))) }

        val state: StateFlow<FeedState<ProfileHealth>> = feed.shown(viewModelScope)

        fun refresh() {
            feed.refresh()
        }
    }
