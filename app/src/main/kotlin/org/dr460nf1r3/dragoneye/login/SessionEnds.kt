package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes

private val ALREADY_ENDED = Outcome.Success(Unit)
private val PAUSE = 1.minutes

/**
 * Tells the stores that a server ended the login of a profile. The process can end right after the session, so each
 * start of the app tells it again. Another user in the place of the one before is also an end. It also repeats each
 * deletion that a store or an earlier process could not complete.
 */
internal class SessionEnds
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val data: AllProfileData,
        private val pending: PendingEnds,
    ) {
        fun follow(scope: CoroutineScope) {
            scope.launch { signedOutProfiles().collect { data.end(it, ProfileEnd.SESSION_ENDED) { ALREADY_ENDED } } }
            scope.launch { repeatPending() }
        }

        // The storage can be free again without a sign that the app can wait for.
        private suspend fun repeatPending() {
            pending.ends.collectLatest { ends ->
                while (ends.isNotEmpty()) {
                    data.repeat()
                    delay(PAUSE)
                }
            }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun signedOutProfiles(): Flow<ProfileId> =
            profiles.profiles
                .map { all -> all.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { all -> all.map(::endsOf).merge() }

        private fun endsOf(profile: ProfileId): Flow<ProfileId> =
            sessions
                .state(profile)
                .filterNot { it is SessionState.Unreadable }
                .map { state -> (state as? SessionState.SignedIn)?.run { user.login } }
                .withPrevious()
                .filter { (before, now) -> now == null || before != null }
                .map { profile }

        private fun Flow<String?>.withPrevious(): Flow<Pair<String?, String?>> =
            distinctUntilChanged()
                .runningFold(Pair<String?, String?>(null, null)) { last, now -> last.second to now }
                .drop(1)
    }
