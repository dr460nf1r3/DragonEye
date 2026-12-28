package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The user of each profile that has a relay. */
class FakeRelayAccountSource(
    var answer: () -> Outcome<RelayAccount> = { Outcome.Success(SAMPLE_ACCOUNT) },
) : RelayAccountSource {
    var requests = 0
        private set

    override suspend fun account(profile: Profile): Outcome<RelayAccount> {
        requests++
        return if (profile.relayUrl == null) Outcome.Failure(StackError.NotFound) else answer()
    }
}

val SAMPLE_ACCOUNT = RelayAccount(name = "anna", devices = 1, maxDevices = 10, scope = AlertScope.EVERYTHING)
