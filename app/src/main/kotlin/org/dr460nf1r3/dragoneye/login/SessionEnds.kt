package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** Tells the [KeptData] of each session that ends, also one that the server ends without a sign-out. */
internal class SessionEnds
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val keptData: KeptData,
    ) {
        /**
         * Call it one time at the start of the process. It does not return. A profile that has no session at the start
         * also counts, because the last process can have ended before this.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        suspend fun follow() {
            profiles.profiles
                .map { all -> all.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { all -> all.map(::endsOf).merge() }
                .collect(keptData::onSessionEnd)
        }

        private fun endsOf(profile: ProfileId): Flow<ProfileId> =
            sessions
                .state(profile)
                .filter { it is SessionState.SignedOut }
                .map { profile }
    }
