package org.dr460nf1r3.dragoneye.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.links.dashboardAt
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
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

        /**
         * Opens the dashboard at the [address] above the open screens. False means that the address does not lead to a
         * dashboard of the active profile.
         */
        internal suspend fun openDashboard(address: String): Boolean {
            val dashboard = profiles.active.first()?.let { dashboardAt(it.grafanaUrl, address) }
            if (dashboard != null) {
                val screen = DashboardKey(uid = dashboard.uid, start = dashboard.start)
                channel.send(LinkedScreens(listOf(screen), isAbove = true))
            }
            return dashboard != null
        }

        internal fun open(link: Link) {
            viewModelScope.launch {
                if (enter(link.profile)) channel.send(link.toScreens())
            }
        }

        // A link can stay longer than its profile, and then the screen of another one must not open in its place.
        private suspend fun enter(id: ProfileId?): Boolean {
            val active = profiles.active.first()
            val isKnown = if (id == null) active != null else profiles.profiles.first().any { it.id == id }
            if (id != null && isKnown && active?.id != id) profiles.activate(id)
            return isKnown
        }
    }
