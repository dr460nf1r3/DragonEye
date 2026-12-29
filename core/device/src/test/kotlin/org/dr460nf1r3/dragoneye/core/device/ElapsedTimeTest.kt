package org.dr460nf1r3.dragoneye.core.device

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import kotlin.time.Duration.Companion.hours

@RunWith(RobolectricTestRunner::class)
class ElapsedTimeTest {
    @Test
    fun `counts while the phone sleeps`() {
        val mark = ElapsedTime.markNow()
        ShadowSystemClock.simulateDeepSleep(Duration.ofHours(8))

        assertEquals(8.hours, mark.elapsedNow())
    }
}
