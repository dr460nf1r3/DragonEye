package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogServer
import java.time.Instant

class FakeLogServer : LogServer {
    override val maximum = 20
    override val source = FakeLogSource(maximum)
    override val profile = SAMPLE_PROFILE
    override val uid = "loki"
    override val now: Instant = Instant.parse("2026-12-01T12:00:00Z")

    override suspend fun store(lines: List<LogLine>) {
        source.receive(*lines.toTypedArray())
    }
}
