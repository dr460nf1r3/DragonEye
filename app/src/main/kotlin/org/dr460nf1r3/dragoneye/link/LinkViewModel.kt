package org.dr460nf1r3.dragoneye.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** Opens what the user touched on the home screen, in the quick settings or in the notifications. */
@HiltViewModel
class LinkViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
    ) : ViewModel() {
        private val channel = Channel<LinkedScreens>(Channel.UNLIMITED)

        /** The screens of each touch. A touch before the first screen is there waits for it. */
        internal val screens: Flow<LinkedScreens> = channel.receiveAsFlow()

        internal fun open(link: Link) {
            viewModelScope.launch {
                enter(link.profile)?.let { channel.send(link.toScreens(it)) }
            }
        }

        // A link can stay longer than its profile, and then the screen of another one must not open in its place.
        private suspend fun enter(id: ProfileId?): ProfileId? {
            val active = profiles.active.first()?.id
            val entered =
                if (id ==
                    null
                ) {
                    active
                } else {
                    id.takeIf { profiles.profiles.first().any { profile -> profile.id == id } }
                }
            if (entered != null && entered != active) profiles.activate(entered)
            return entered
        }
    }
