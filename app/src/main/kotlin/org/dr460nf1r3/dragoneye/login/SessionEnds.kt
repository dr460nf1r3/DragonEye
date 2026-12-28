package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.io.IOException
import javax.inject.Inject

/**
 * Tells the stores that a server ended the login of a profile. The process can end right after the session, so each
 * start of the app tells it again.
 */
internal class SessionEnds
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val data: AllProfileData,
        private val logger: Logger,
    ) {
        fun follow(scope: CoroutineScope) {
            scope.launch { signedOutProfiles().collect { forget(it) } }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun signedOutProfiles(): Flow<ProfileId> =
            profiles.profiles
                .map { all -> all.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { all -> all.map(::endsOf).merge() }

        private fun endsOf(profile: ProfileId): Flow<ProfileId> =
            sessions.state(profile).filter { it == SessionState.SignedOut }.map { profile }

        private suspend fun forget(profile: ProfileId) =
            try {
                data.forget(profile, ProfileEnd.SESSION_ENDED)
            } catch (exception: IOException) {
                logger.warn("Some data of a session that ended was not deleted", exception)
            }
    }
