package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Keeps the tokens in memory. As in the app, a token belongs to the relay URL of the profile. */
class FakeRelayTokens(
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null,
) : RelayTokens {
    private val saved = MutableStateFlow(emptyMap<ProfileId, Pair<String, String>>())

    /** What the user pasted for a profile. */
    fun tokenOf(profile: ProfileId): String? = saved.value[profile]?.second

    override fun isSaved(profile: Profile): Flow<Boolean> =
        saved.map { it[profile.id]?.first == profile.relayUrl && profile.relayUrl != null }.distinctUntilChanged()

    override suspend fun save(
        profile: Profile,
        pasted: String,
    ): Outcome<Unit> {
        val url = profile.relayUrl ?: return Outcome.Failure(StackError.NotFound)
        return error.orElse { saved.update { it + (profile.id to (url to pasted)) } }
    }

    override suspend fun delete(profile: ProfileId): Outcome<Unit> = error.orElse { saved.update { it - profile } }
}
