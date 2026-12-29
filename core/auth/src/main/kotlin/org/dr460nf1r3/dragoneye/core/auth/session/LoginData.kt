package org.dr460nf1r3.dragoneye.core.auth.session

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Completes a sign-out whose login could not be deleted. The profile can have a new login already, so this deletes only
 * what [org.dr460nf1r3.dragoneye.core.model.EndedLogins] has. A login that ends by itself or with the address of
 * Grafana is not one of them, because [SessionCredentials] deletes it.
 */
internal class LoginData(
    private val vault: SessionVault,
) : ProfileData {
    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT -> vault.deleteEnded()
            ProfileEnd.SESSION_ENDED, ProfileEnd.MOVED -> Outcome.Success(Unit)
        }
}
