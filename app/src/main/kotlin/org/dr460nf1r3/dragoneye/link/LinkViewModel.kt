package org.dr460nf1r3.dragoneye.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.links.SharedLink
import org.dr460nf1r3.dragoneye.core.dashboard.links.dashboardAt
import org.dr460nf1r3.dragoneye.core.dashboard.links.sharedLinkIn
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import javax.inject.Inject

/** Opens what the user touched on the home screen, in the quick settings or in the notifications. */
@HiltViewModel
class LinkViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
    ) : ViewModel() {
        private val changes = Mutex()
        private val channel = Channel<LinkedScreens>(Channel.UNLIMITED)

        /** The screens of each touch. A touch before the first screen is there waits for it. */
        internal val screens: Flow<LinkedScreens> = channel.receiveAsFlow()

        private val mutableShared = MutableStateFlow<SharedLink?>(null)

        /** What the user must answer or read after another app shared a text. Null after the answer. */
        internal val shared: StateFlow<SharedLink?> = mutableShared.asStateFlow()

        /**
         * Opens the dashboard at the [address] above the open screens. False means that the address does not lead to a
         * dashboard of the active profile.
         */
        internal suspend fun openDashboard(address: String): Boolean {
            val profile = profiles.active.first()
            val dashboard = profile?.let { dashboardAt(it.grafanaUrl, address) } ?: return false
            val screen = DashboardKey(uid = dashboard.uid, start = dashboard.start)
            channel.send(LinkedScreens(profile.id, listOf(screen), isAbove = true))
            return true
        }

        /** Opens the dashboard of the link in the [text]. It asks if several profiles have the server. */
        internal fun share(text: String) {
            viewModelScope.launch {
                val link = sharedLinkIn(text, profiles.profiles.first())
                val owner = (link as? SharedLink.ToDashboard)?.run { profiles.singleOrNull() }
                if (owner == null) mutableShared.value = link else openShared(link, owner.id)
            }
        }

        /** Opens the shared link in one of its profiles. */
        internal fun openShared(
            link: SharedLink.ToDashboard,
            profile: ProfileId,
        ) {
            closeShared()
            openIn(profile) { link.toScreens(it) }
        }

        internal fun closeShared() {
            mutableShared.value = null
        }

        /** The form is empty, because an unknown app wrote the address. */
        internal fun addProfile() {
            closeShared()
            viewModelScope.launch {
                val active = profiles.active.first()?.id
                val form = ProfileFormKey(id = null, isOnboarding = active == null)
                channel.send(LinkedScreens(active, listOf(form), isAbove = true))
            }
        }

        internal fun open(link: Link) = openIn(link.profile) { link.toScreens(it) }

        /** Makes the [profile] the active one and opens the [screen] above the ones that stay open. */
        internal fun openAbove(
            profile: ProfileId,
            screen: NavKey,
        ) = openIn(profile) { LinkedScreens(it, listOf(screen), isAbove = true) }

        // The screens wait for their profile, so two of them must not change the active one at the same time.
        private fun openIn(
            profile: ProfileId?,
            screens: (ProfileId) -> LinkedScreens,
        ) {
            viewModelScope.launch {
                changes.withLock { enter(profile)?.let { channel.send(screens(it)) } }
            }
        }

        // A link can stay longer than its profile, and then the screen of another one must not open in its place.
        private suspend fun enter(id: ProfileId?): ProfileId? {
            val active = profiles.active.first()?.id
            val entered =
                if (id == null) {
                    active
                } else {
                    profiles.profiles
                        .first()
                        .map(Profile::id)
                        .find { it == id }
                }
            val isEntered = entered == null || entered == active || profiles.activate(entered) is Outcome.Success
            return entered.takeIf { isEntered }
        }
    }
