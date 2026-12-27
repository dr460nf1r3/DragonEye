package org.dr460nf1r3.dragoneye.feature.query.target.listing

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.query.target.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class ListingFeedTest {
    private var reads = 0
    private val feed =
        ListingFeed(FakeProfileStore(SAMPLE_PROFILE), MovedClock()) {
            reads++
            Outcome.Failure(StackError.SignedOut)
        }

    @Test
    fun `a screen that comes back with a problem loads one time`() =
        runTest {
            val states = feed.filtered(backgroundScope, flowOf(Unit)) { list: Nothing, _ -> list }
            val screen = backgroundScope.launch { states.collect {} }
            runCurrent()
            screen.cancel()
            testScheduler.advanceTimeBy(1.minutes)
            assertEquals(1, reads)

            feed.retryProblem()
            backgroundScope.launch { states.collect {} }
            runCurrent()
            assertEquals(2, reads)
        }
}
