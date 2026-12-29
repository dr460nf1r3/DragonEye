package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Each profile belongs to the user of the [sessions]. */
class FakeProfileOwners(
    private val sessions: Sessions = sessionsOf(SAMPLE_PROFILE),
    /** Each profile exists and has its address if it is null. */
    private val profiles: ProfileStore? = null,
) : ProfileOwners {
    override fun owner(profile: Profile): Flow<String?> =
        combine(sessions.loginNames(profile.id), profiles?.profiles ?: flowOf(listOf(profile))) { user, all ->
            val isCurrent = all.any { it.id == profile.id && it.grafanaUrl == profile.grafanaUrl }
            if (user != null && isCurrent) "$user at ${profile.grafanaUrl}" else null
        }
}
