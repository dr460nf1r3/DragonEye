package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class WallClockAccessTest {
    private val rule = WallClockAccess(Config.empty)

    @Test
    fun `finds a direct read of the clock`() {
        rule.assertFinds(
            "val now = Instant.now()",
            "val now = java.time.Instant.now()",
            "val today = LocalDate.now()",
            "val now = Clock.System.now()",
            "val now = System.currentTimeMillis()",
            "val now = java.lang.System.currentTimeMillis()",
            correction = "Inject a Clock",
        )
    }

    @Test
    fun `accepts a read from an injected clock`() {
        rule.assertAccepts(
            "fun now(clock: Clock) = Instant.now(clock)",
            "fun now(clock: Clock) = clock.now()",
            "fun elapsed() = System.nanoTime()",
        )
    }
}
