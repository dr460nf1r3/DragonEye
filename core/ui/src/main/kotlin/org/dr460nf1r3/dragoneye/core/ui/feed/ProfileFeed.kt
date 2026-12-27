package org.dr460nf1r3.dragoneye.core.ui.feed

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.time.Clock

/** Reads content for the active profile when a screen opens, and again after each [refresh]. */
public class ProfileFeed<T>(
    profiles: ProfileStore,
    private val clock: Clock,
    private val read: suspend (Profile) -> Outcome<T>,
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private var hasProblem = false
    private var last: Pair<Profile, FeedState.Loaded<T>>? = null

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

    // The next answer is also the one for a request that came before it.
    private fun contents(profile: Profile): Flow<FeedState<T>> =
        flow {
            while (true) {
                val before = last?.takeIf { (owner, _) -> owner == profile }?.second
                requests.tryReceive()
                emit(before?.copy(isRefreshing = true) ?: FeedState.Loading)
                val answer = answer(profile, before)
                if (answer is FeedState.Loaded) last = profile to answer
                emit(answer)
                requests.receive()
            }
        }

    private suspend fun answer(
        profile: Profile,
        before: FeedState.Loaded<T>?,
    ): FeedState<T> =
        when (val outcome = read(profile).also { hasProblem = it is Outcome.Failure }) {
            is Outcome.Success -> FeedState.Loaded(outcome.value, loadedAt = clock.instant())
            is Outcome.Failure -> before?.copy(problem = outcome.error) ?: FeedState.Failed(outcome.error)
        }
}
