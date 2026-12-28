package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteControlTest {
    private val source = FakeAlertSource()
    private val silences = FakeSilenceControl()
    private val appLock = FakeAppLockSettings()
    private val unlock = FakeDeviceUnlock()
    private val control = RemoteControl(source, silences, ConfirmationGuard(appLock, unlock))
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

            assertTrue(submit(isConfirmed = true).isSaved())
            assertEquals("the app lock is off", 0, unlock.requests)
        }

    @Test
    fun `the profile decides how many alerts need no confirmation`() =
        runTest {
            source.alerts += nodes(2)
            val careful = SAMPLE_PROFILE.copy(silenceRules = SilenceRules(confirmationLimit = 1))

            val answer = control.submit(careful, draft, isConfirmed = false)

            assertEquals(Outcome.Success(Submission.NeedsConfirmation(alerts = 2)), answer)
        }

    @Test
    fun `with the app lock on, a confirmation counts only after an unlock`() =
        runTest {
            source.alerts += nodes(11)
            appLock.enabled.value = true
            val refusals =
                listOf(
                    UnlockResult.Dismissed,
                    UnlockResult.NoScreenLock,
                    UnlockResult.NoPrompt,
                    UnlockResult.Failed("Too many attempts"),
                )

            assertEquals(question(), submit(isConfirmed = false))
            assertEquals("the question comes first", 0, unlock.requests)
            refusals.forEach { refusal ->
                unlock.result = refusal
                assertEquals(question(refusal), submit(isConfirmed = true))
            }
            assertEquals(emptyList<SilenceDraft>(), silences.saved)

            unlock.result = UnlockResult.Unlocked
            assertTrue(submit(isConfirmed = true).isSaved())
        }

    @Test
    fun `a silence within the limit needs no unlock`() =
        runTest {
            source.alerts += nodes(10)
            appLock.enabled.value = true

            assertTrue(submit(isConfirmed = false).isSaved())
            assertEquals(0, unlock.requests)
        }

    @Test
    fun `without a guard no confirmation counts`() =
        runTest {
            source.alerts += nodes(11)

            val answer = RemoteControl(source, silences).submit(SAMPLE_PROFILE, draft, isConfirmed = true)

            assertEquals(question(UnlockResult.NoPrompt), answer)
            assertEquals(emptyList<SilenceDraft>(), silences.saved)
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

    private fun question(refusal: UnlockResult.Refused? = null) =
        Outcome.Success(Submission.NeedsConfirmation(alerts = 11, refusal = refusal))

    private fun Outcome<Submission>.isSaved() = (this as Outcome.Success).value is Submission.Saved

    private fun nodes(count: Int) = List(count) { alert("job" to "node", "instance" to "$it") }
}
