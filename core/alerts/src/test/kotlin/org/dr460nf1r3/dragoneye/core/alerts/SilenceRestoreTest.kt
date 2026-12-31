package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class SilenceRestoreTest {
    private val hour = Duration.ofHours(1)
    private val control = FakeSilenceControl()
    private val old = silence(SilenceState.ACTIVE, start = NOW - hour, end = NOW + hour)
    private val ended = old.copy(state = SilenceState.EXPIRED, end = NOW)

    @Test
    fun `a silence that already covers the same is used again`() =
        runTest {
            control.silences += listOf(ended, old.copy(id = SilenceId("two")))

            assertEquals(Outcome.Success(SilenceId("two")), control.restore(SAMPLE_PROFILE, old))
            assertEquals(emptyList<SilenceDraft>(), control.saved)
        }

    @Test
    fun `an expired silence, another end or another comment covers something else`() =
        runTest {
            control.silences +=
                listOf(
                    ended,
                    old.copy(id = SilenceId("two"), end = NOW + hour.multipliedBy(2)),
                    old.copy(id = SilenceId("three"), comment = "Another reason"),
                    old.copy(id = SilenceId("four"), matchers = listOf("job" equalTo "other")),
                    old.copy(id = SilenceId("five"), state = SilenceState.PENDING, start = NOW + hour),
                )

            control.restore(SAMPLE_PROFILE, old)

            assertEquals(listOf(old.toDraft().copy(id = null, start = null)), control.saved)
        }

    /** Alertmanager makes a new silence for the ID of an ended one, and each further undo would make another one. */
    @Test
    fun `an extended silence that somebody ended gets only one copy`() =
        runTest {
            control.silences += ended

            repeat(2) { control.restore(SAMPLE_PROFILE, old) }

            assertEquals(listOf(null), control.saved.map { it.id })
        }

    @Test
    fun `a silence that did not start keeps its start`() =
        runTest {
            val pending = old.copy(state = SilenceState.PENDING, start = NOW + Duration.ofMinutes(1))
            control.silences += pending.copy(state = SilenceState.EXPIRED)

            control.restore(SAMPLE_PROFILE, pending)

            assertEquals(listOf(pending.toDraft().copy(id = null)), control.saved)
        }

    @Test
    fun `a silence that started too early gets its later start again`() =
        runTest {
            val pending = old.copy(state = SilenceState.PENDING, start = NOW + Duration.ofMinutes(1))
            control.silences += pending.copy(state = SilenceState.ACTIVE, start = NOW)

            control.restore(SAMPLE_PROFILE, pending)

            assertEquals(listOf(pending.toDraft()), control.saved)
        }

    @Test
    fun `a copy that started after the earlier start is used again`() =
        runTest {
            val pending = old.copy(state = SilenceState.PENDING, start = NOW - Duration.ofMinutes(1))
            control.silences += pending.copy(id = SilenceId("two"), state = SilenceState.ACTIVE, start = NOW)

            assertEquals(Outcome.Success(SilenceId("two")), control.restore(SAMPLE_PROFILE, pending))
            assertEquals(emptyList<SilenceDraft>(), control.saved)
        }

    @Test
    fun `nothing is saved if the silences cannot be read`() =
        runTest {
            control.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), control.restore(SAMPLE_PROFILE, old))
            assertEquals(emptyList<SilenceDraft>(), control.saved)
        }
}
