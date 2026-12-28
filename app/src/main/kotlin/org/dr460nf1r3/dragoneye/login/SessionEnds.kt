package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.login
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.io.IOException
import javax.inject.Inject

/**
 * Tells the stores that a server ended the login of a profile. The process can end right after the session, so each
 * start of the app tells it again. Another user in the place of the one before is also an end.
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
            sessions
                .login(profile)
                .withPrevious()
                .filter { (before, now) -> now == null || before != null }
                .map { profile }

        private fun Flow<String?>.withPrevious(): Flow<Pair<String?, String?>> =
            distinctUntilChanged()
                .runningFold(Pair<String?, String?>(null, null)) { last, now -> last.second to now }
                .drop(1)

        private suspend fun forget(profile: ProfileId) =
            try {
                data.forget(profile, ProfileEnd.SESSION_ENDED)
            } catch (exception: IOException) {
                logger.warn("Some data of a session that ended was not deleted", exception)
            }
    }
