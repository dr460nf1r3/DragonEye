package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.feed.ProfileFeed
import org.dr460nf1r3.dragoneye.feature.query.listing.RefreshableModel
import org.dr460nf1r3.dragoneye.feature.query.listing.SavedChoice
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import java.time.Clock

private const val HEALTH = "health"
private const val POOLS = "pools"
private const val SEARCH = "search"

@HiltViewModel(assistedFactory = TargetsViewModel.Factory::class)
internal class TargetsViewModel
    @AssistedInject
    constructor(
        @Assisted key: TargetsKey,
        saved: SavedStateHandle,
        profiles: ProfileStore,
        source: TargetSource,
        network: DeviceNetwork,
        clock: Clock,
    ) : RefreshableModel() {
        override val feed = ProfileFeed(profiles = profiles, network = network, clock = clock, read = source::targets)
        private val health = SavedChoice(saved, HEALTH, first = listOfNotNull(key.health?.name))
        private val pools = SavedChoice(saved, POOLS)
        private val search = saved.getMutableStateFlow(key = SEARCH, initialValue = "")
        private val filter: Flow<TargetFilter> =
            combine(flow = health.values, flow2 = pools.values, flow3 = search) { health, pools, text ->
                TargetFilter(health.mapTo(mutableSetOf(), ScrapeTarget.Health::valueOf), pools, text)
            }

        val state: StateFlow<FeedState<TargetOverview>> =
            feed.filtered(viewModelScope, filter, List<ScrapeTarget>::overview)

        fun search(text: String) {
            search.value = text
        }

        fun toggle(health: ScrapeTarget.Health) {
            this.health.toggle(health.name)
        }

        fun togglePool(name: String) {
            pools.toggle(name)
        }

        fun clearFilter() {
            health.clear()
            pools.clear()
            search.value = ""
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: TargetsKey): TargetsViewModel
        }
    }
