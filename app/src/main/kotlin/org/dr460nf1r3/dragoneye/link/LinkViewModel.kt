package org.dr460nf1r3.dragoneye.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.surface.enter
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import javax.inject.Inject

/** Opens what the user tapped on the home screen. */
@HiltViewModel
class LinkViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
    ) : ViewModel() {
        private val channel = Channel<List<NavKey>>(Channel.CONFLATED)

        /** The screens of the last tap, the visible one last. A tap before the first screen is there waits for it. */
        val screens: Flow<List<NavKey>> = channel.receiveAsFlow()

        fun open(destination: SurfaceDestination) {
            viewModelScope.launch {
                if (profiles.enter(destination)) channel.send(destination.screens())
            }
        }

        private fun SurfaceDestination.screens(): List<NavKey> =
            when (this) {
                is SurfaceDestination.Alerts -> listOf(AlertListKey())
                is SurfaceDestination.Dashboard -> listOf(DashboardListKey, DashboardKey(uid))
                SurfaceDestination.NewSilence -> listOf(AlertListKey(), SilenceFormKey())
            }
    }
