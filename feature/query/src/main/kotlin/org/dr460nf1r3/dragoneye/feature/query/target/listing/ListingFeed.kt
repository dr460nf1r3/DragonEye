package org.dr460nf1r3.dragoneye.feature.query.target.listing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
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

// A screen that rotates must not load again.
private const val ROTATION_MILLIS = 5_000L

/** Reads a list for the active profile when a screen opens, and again after each [refresh]. */
internal class ListingFeed<T>(
    profiles: ProfileStore,
    private val clock: Clock,
    private val read: suspend (Profile) -> Outcome<T>,
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private var hasProblem = false
    private var last: Pair<Profile, Listing.Loaded<T>>? = null

    private val states: Flow<Listing<T>> =
        profiles.active.distinctUntilChanged().flatMapLatest { profile ->
            if (profile == null) flowOf(Listing.NoProfile) else listings(profile)
        }

    fun refresh() {
        requests.trySend(Unit)
    }

    /** Loads again only if the last answer was an error. */
    fun retryProblem() {
        if (hasProblem) refresh()
    }

    fun <F, R> filtered(
        scope: CoroutineScope,
        filter: Flow<F>,
        change: (T, F) -> R,
    ): StateFlow<Listing<R>> =
        combine(states, filter) { listing, chosen -> listing.map { change(it, chosen) } }
            .stateIn(scope, SharingStarted.WhileSubscribed(ROTATION_MILLIS), Listing.Loading)

    // The next answer is also the one for a request that came before it.
    private fun listings(profile: Profile): Flow<Listing<T>> =
        flow {
            while (true) {
                val before = last?.takeIf { (owner, _) -> owner == profile }?.second
                requests.tryReceive()
                emit(before?.copy(isRefreshing = true) ?: Listing.Loading)
                val answer = answer(profile, before)
                if (answer is Listing.Loaded) last = profile to answer
                emit(answer)
                requests.receive()
            }
        }

    private suspend fun answer(
        profile: Profile,
        before: Listing.Loaded<T>?,
    ): Listing<T> =
        when (val outcome = read(profile).also { hasProblem = it is Outcome.Failure }) {
            is Outcome.Success -> Listing.Loaded(outcome.value, loadedAt = clock.instant())
            is Outcome.Failure -> before?.copy(problem = outcome.error) ?: Listing.Failed(outcome.error)
        }
}
