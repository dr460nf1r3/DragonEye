package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import java.time.Instant

@Immutable
internal sealed interface StackHealthState {
    data object Loading : StackHealthState

    data object NoProfile : StackHealthState

    /** There is no state for an error, because each part of the [health] has its own. */
    data class Loaded(
        val profile: String,
        val health: StackHealth,
        /** The uptimes end here. */
        val readAt: Instant,
        val isRefreshing: Boolean = false,
    ) : StackHealthState
}
