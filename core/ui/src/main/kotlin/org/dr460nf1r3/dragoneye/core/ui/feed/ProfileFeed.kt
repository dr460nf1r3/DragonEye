package org.dr460nf1r3.dragoneye.core.ui.feed

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptFeed
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import java.time.Clock

/** Reads content for the active profile when a screen opens, and again after each [refresh]. */
public class ProfileFeed<T>(
    profiles: ProfileStore,
    network: DeviceNetwork,
    clock: Clock,
    read: suspend (Profile) -> Outcome<T>,
) {
    private val feed = KeptFeed(network, KeptAttempt(clock, read = read))
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private var hasProblem = false

    private val states: Flow<FeedState<T>> =
        profiles.active.distinctUntilChanged().flatMapLatest { profile ->
            if (profile == null) flowOf(FeedState.NoProfile) else contents(profile)
        }

    public fun refresh() {
        requests.trySend(Unit)
    }

    /** Loads again only if the last answer was an error. */
    public fun retryProblem() {
        if (hasProblem) refresh()
    }

    /** Reads as long as a screen shows the state. */
    public fun shown(scope: CoroutineScope): StateFlow<FeedState<T>> = states.keptIn(scope)

    /** The [shown] state with the content that the [filter] leaves. */
    public fun <F, R> filtered(
        scope: CoroutineScope,
        filter: Flow<F>,
        change: (T, F) -> R,
    ): StateFlow<FeedState<R>> =
        combine(states, filter) { state, chosen -> state.map { change(it, chosen) } }
            .keptIn(scope)

    private fun <R> Flow<FeedState<R>>.keptIn(scope: CoroutineScope): StateFlow<FeedState<R>> =
        stateIn(scope, KEEP_FOR_ROTATION, FeedState.Loading)

    // The first attempt is also the one for a request that came before it.
    private fun contents(profile: Profile): Flow<FeedState<T>> =
        flow {
            requests.tryReceive()
            emitAll(requests.receiveAsFlow().onStart { emit(Unit) }.flatMapLatest { feed.readings(profile) })
        }.map { reading ->
            hasProblem = reading.problem != null && !reading.isLoading
            reading.toState()
        }
}

internal fun <T> FeedReading<T>.toState(): FeedState<T> {
    val known = last
    return when {
        known != null -> {
            FeedState.Loaded(
                content = known.value,
                time = DataTime(known.readAt, isOutdated = problem != null),
                isRefreshing = isLoading,
                problem = problem,
            )
        }

        isLoading -> {
            FeedState.Loading
        }

        else -> {
            problem?.let { FeedState.Failed(it) } ?: FeedState.Loading
        }
    }
}
