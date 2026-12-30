package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Says for whom an answer is. */
internal class SessionUsers(
    private val vault: SessionVault,
) {
    /**
     * The login name of the session that works with this [profile], or null without one. A failure says that the phone
     * cannot read it at the moment.
     */
    fun watch(profile: Profile): Flow<Outcome<String?>> = vault.logins.map { it.userOf(profile) }.distinctUntilChanged()

    suspend fun current(profile: Profile): Outcome<String?> = watch(profile).first()

    private fun StoredLogins?.userOf(profile: Profile): Outcome<String?> =
        if (this == null) {
            Outcome.Failure(StackError.StorageFailed)
        } else {
            Outcome.Success(sessions[profile.id]?.takeIf { it.isFor(profile) }?.login)
        }
}
