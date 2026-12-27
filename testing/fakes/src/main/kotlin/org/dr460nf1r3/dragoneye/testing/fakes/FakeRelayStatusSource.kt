package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.RelayStatusSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Instant

class FakeRelayStatusSource : RelayStatusSource {
    var answer: Outcome<RelayStatus> = Outcome.Success(RelayStatus(version = "0.3.0", startedAt = Instant.EPOCH))
    var reads = 0
        private set

    override suspend fun status(profile: Profile): Outcome<RelayStatus> {
        reads++
        return answer
    }
}
