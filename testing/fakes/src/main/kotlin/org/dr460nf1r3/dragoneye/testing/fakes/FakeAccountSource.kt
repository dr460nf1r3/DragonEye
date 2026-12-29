package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.AccountSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gives the [account] of the test and counts how often the app asks for it. */
class FakeAccountSource(
    var account: Outcome<Account>,
) : AccountSource {
    var calls = 0
        private set

    override suspend fun account(profile: Profile): Outcome<Account> {
        calls += 1
        return account
    }
}
