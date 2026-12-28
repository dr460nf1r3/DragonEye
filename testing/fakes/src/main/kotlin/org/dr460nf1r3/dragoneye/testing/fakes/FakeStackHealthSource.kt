package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.model.Profile

class FakeStackHealthSource(
    var health: StackHealth,
) : StackHealthSource {
    var reads = 0
        private set

    override suspend fun read(profile: Profile): StackHealth {
        reads++
        return health
    }
}
