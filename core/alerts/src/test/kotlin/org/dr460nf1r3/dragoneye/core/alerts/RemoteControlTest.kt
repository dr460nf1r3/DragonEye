package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteControlTest {
    private val source = FakeAlertSource()
    private val silences = FakeSilenceControl()
    private val control = RemoteControl(source, silences)
    private val draft =
        SilenceDraft(
            matchers = listOf("job" equalTo "node"),
            end = NOW.plusSeconds(60),
            creator = "Dragon",
            comment = "Work",
        )

    @Test
    fun `saves a silence that matches as many alerts as the limit`() =
        runTest {
            source.alerts += nodes(10) + alert("job" to "web")

            val submission = submit(isConfirmed = false)

            assertEquals(listOf(draft), silences.saved)
            assertEquals(Outcome.Success(Submission.Saved(silences.silences.single().id)), submission)
        }

    @Test
    fun `asks before it silences more alerts than the limit`() =
        runTest {
            source.alerts += nodes(11)

            assertEquals(Outcome.Success(Submission.NeedsConfirmation(alerts = 11)), submit(isConfirmed = false))
            assertEquals(emptyList<SilenceDraft>(), silences.saved)

            assertTrue((submit(isConfirmed = true) as Outcome.Success).value is Submission.Saved)
        }

    @Test
    fun `saves nothing when it cannot count the alerts`() =
        runTest {
            source.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), submit(isConfirmed = false))
            assertEquals(emptyList<SilenceDraft>(), silences.saved)
        }

    @Test
    fun `gives the reason when the server refuses the silence`() =
        runTest {
            silences.error = StackError.Forbidden("no")

            assertEquals(Outcome.Failure(StackError.Forbidden("no")), submit(isConfirmed = false))
        }

    private suspend fun submit(isConfirmed: Boolean) = control.submit(SAMPLE_PROFILE, draft, isConfirmed)

    private fun nodes(count: Int) = List(count) { alert("job" to "node", "instance" to "$it") }
}
