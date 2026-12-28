package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import java.time.Instant

class FakeActionLog :
    FakeFile(),
    ActionLog {
    private val ends = mutableMapOf<String, Instant>()

    override suspend fun add(
        id: String,
        until: Instant,
        now: Instant,
    ): Boolean {
        open()
        ends.values.removeAll { it < now }
        return ends.put(id, until) == null
    }
}
