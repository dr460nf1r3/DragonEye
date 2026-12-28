package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.push.AppScope
import javax.inject.Inject

/**
 * Tells the [keptData] of each profile without a session. A session can also end by itself, for example when Grafana
 * refuses its token, and then nobody calls the sign-out. The start of the process counts too, because the last one
 * could end before the deletion.
 */
internal class SessionEnds
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val keptData: KeptData,
        @param:AppScope private val scope: CoroutineScope,
    ) {
        fun start() {
            scope.launch { profiles.mergeEach(::endsOf).collect(keptData::onSessionEnd) }
        }

        private fun endsOf(profile: ProfileId): Flow<ProfileId> =
            sessions.loginNames(profile).filter { it == null }.map { profile }
    }
