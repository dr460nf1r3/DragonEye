package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class SilenceTakeBackTest {
    private val hour = Duration.ofHours(1)
    private val control = FakeSilenceControl()
    private val before = silence(SilenceState.ACTIVE, start = NOW - hour, end = NOW + hour)
    private val new = before.copy(id = SilenceId("two"), matchers = listOf("job" equalTo "other"))

    @Test
    fun `restores the earlier silence and ends the new one`() =
        runTest {
            control.silences += listOf(before.copy(state = SilenceState.EXPIRED), new)

            assertEquals(Outcome.Success(Unit), takeBack(new.id, before))

            val active = control.silences.filter { it.state == SilenceState.ACTIVE }
            assertEquals(listOf(before.matchers), active.map { it.matchers })
        }

    @Test
    fun `ends nothing if the earlier silence does not come back`() =
        runTest {
            control.silences += new
            control.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), takeBack(new.id, before))
            assertEquals(listOf(new), control.silences)
        }

    @Test
    fun `an earlier silence that is over by now stays over`() =
        runTest {
            control.silences += new

            takeBack(new.id, before.copy(end = NOW))

            assertEquals(emptyList<SilenceDraft>(), control.saved)
            assertEquals(listOf(SilenceState.EXPIRED), control.silences.map { it.state })
        }

    private suspend fun takeBack(
        saved: SilenceId?,
        before: Silence?,
    ) = control.takeBack(profile = SAMPLE_PROFILE, saved = saved, before = before, now = NOW)
}
