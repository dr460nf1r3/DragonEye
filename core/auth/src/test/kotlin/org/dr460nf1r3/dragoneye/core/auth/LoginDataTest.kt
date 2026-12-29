package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.session.LoginData
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.StoredSession
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract

/** The vault itself deletes a login that ends without the user. The late answer is the renewal of a token. */
class LoginDataTest : ProfileDataContract(ends = setOf(ProfileEnd.SIGNED_OUT, ProfileEnd.DELETED)) {
    private val pending = FakePendingEnds()
    private val vault = SessionVault(FakeSealedStorage(), pending, FakeLogger())
    private val login = LoginData(vault)
    private val last = sessionOf(SAMPLE_PROFILE, number = 0)
    private var hasEnded = false

    override val data =
        object : ProfileData {
            override suspend fun forget(
                profile: ProfileId,
                end: ProfileEnd,
            ): Outcome<Unit> {
                pending.add(PendingEnd(profile, end))
                hasEnded = true
                return login.forget(profile, end)
            }
        }

    override suspend fun write(profile: Profile) {
        if (hasEnded) vault.replace(session = last, next = sessionOf(profile, number = 2)) else vault.add(last)
        hasEnded = false
    }

    override suspend fun hasData(profile: Profile): Boolean = vault.logins.first()?.run { sessions[profile.id] } != null

    private fun sessionOf(
        profile: Profile,
        number: Int,
    ) = StoredSession(
        profile = profile,
        user = UserIdentity(login = "dragon", displayName = null, email = null),
        credential = PasswordCredential("dragon", Secret("$number")),
    )
}
