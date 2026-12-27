package org.dr460nf1r3.dragoneye.push

import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The form saves the token after the profile, so the registration that follows the profile comes too early. */
internal class RelayTokensWithPush(
    private val tokens: RelayTokens,
    private val sync: PushSync,
) : RelayTokens by tokens {
    override suspend fun save(
        profile: Profile,
        pasted: String,
    ): Outcome<Unit> = tokens.save(profile, pasted).also { if (it is Outcome.Success) sync.onChanged() }
}
