package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.login
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners

/** Each profile belongs to the user of the [sessions]. */
class FakeProfileOwners(
    private val sessions: Sessions = FakeSessions().apply { setState(SAMPLE_PROFILE.id, signedInAs("dragon")) },
) : ProfileOwners {
    override fun owner(profile: Profile): Flow<String?> =
        sessions.login(profile.id).map { user -> user?.let { "$it at ${profile.grafanaUrl}" } }
}
