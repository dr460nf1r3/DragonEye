package org.dr460nf1r3.dragoneye.push

import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * A new token can belong to another user, who cannot remove the device of the first one. The phone thus leaves with
 * the old token. The form saves the token after the profile, so the registration that follows the profile comes too
 * early. The next one also comes after a failure, because the phone left and still has the old token.
 */
internal class RelayTokensWithPush(
    private val tokens: RelayTokens,
    private val exit: RelayExit,
    private val sync: PushSync,
) : RelayTokens by tokens {
    override suspend fun save(
        profile: Profile,
        pasted: String,
    ): Outcome<Unit> {
        exit.leave(profile)
        return tokens.save(profile, pasted).also { sync.onChanged() }
    }
}
