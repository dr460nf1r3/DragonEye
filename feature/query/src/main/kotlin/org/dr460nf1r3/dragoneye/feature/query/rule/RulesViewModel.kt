package org.dr460nf1r3.dragoneye.feature.query.rule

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
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.feed.ProfileFeed
import org.dr460nf1r3.dragoneye.feature.query.listing.RefreshableModel
import org.dr460nf1r3.dragoneye.feature.query.listing.SavedChoice
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import java.time.Clock

private const val STATES = "states"
private const val HEALTH = "health"
private const val SEARCH = "search"

@HiltViewModel(assistedFactory = RulesViewModel.Factory::class)
internal class RulesViewModel
    @AssistedInject
    constructor(
        @Assisted key: RulesKey,
        saved: SavedStateHandle,
        profiles: ProfileStore,
        source: RuleSource,
        network: DeviceNetwork,
        clock: Clock,
    ) : RefreshableModel() {
        override val feed = ProfileFeed(profiles = profiles, network = network, clock = clock, read = source::rules)
        private val states = SavedChoice(saved, STATES)
        private val health = SavedChoice(saved, HEALTH, first = listOfNotNull(key.health?.name))
        private val search = saved.getMutableStateFlow(key = SEARCH, initialValue = key.search)
        private val filter: Flow<RuleFilter> =
            combine(flow = states.values, flow2 = health.values, flow3 = search) { states, health, text ->
                RuleFilter(
                    states = states.mapTo(mutableSetOf(), Rule.State::valueOf),
                    health = health.mapTo(mutableSetOf(), Rule.Health::valueOf),
                    search = text,
                )
            }

        val state: StateFlow<FeedState<RuleOverview>> =
            feed.filtered(viewModelScope, filter, List<RuleGroup>::overview)

        fun search(text: String) {
            search.value = text
        }

        fun toggle(state: Rule.State) {
            states.toggle(state.name)
        }

        fun toggle(health: Rule.Health) {
            this.health.toggle(health.name)
        }

        fun clearFilter() {
            states.clear()
            health.clear()
            search.value = ""
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: RulesKey): RulesViewModel
        }
    }
