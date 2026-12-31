package org.dr460nf1r3.dragoneye.feature.silences.action

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.ReplacingControl
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.junit.Assert.assertEquals
import org.junit.Test

class SilenceActionsTest {
    private val silences = FakeSilenceControl()
    private val screens = ScreenEnvironment(silences = silences, server = ReplacingControl(silences))
    private val actions = screens.actions

    @Test
    fun `the undo of a new silence ends it`() =
        runTest {
            val draft = EXPIRED.toDraft().copy(id = null, start = null, end = NOW + HOUR)

            undo(SilenceChange(PROFILE, saved = submit(draft), before = null))

            assertEquals(listOf(SilenceState.EXPIRED), silences.silences.map { it.state })
        }

    @Test
    fun `the undo of an extension gives the silence its earlier end`() =
        runTest {
            val before = silence("one")
            silences.silences += before

            val saved = submit(before.toDraft().copy(end = NOW + HOUR.multipliedBy(5)))
            undo(SilenceChange(PROFILE, saved, before))

            assertEquals(listOf(before), silences.silences)
        }

    @Test
    fun `the undo of new matchers restores the old ones and ends the new silence`() =
        runTest {
            val before = silence("one")
            silences.silences += before

            val saved = submit(before.toDraft().copy(matchers = listOf(NODES)))
            undo(SilenceChange(PROFILE, saved, before))

            val active = silences.silences.single { it.state == SilenceState.ACTIVE }
            assertEquals(before.matchers to before.end, active.matchers to active.end)
        }

    @Test
    fun `the undo of a repeated silence does not bring back the expired one`() =
        runTest {
            silences.silences += EXPIRED
            val saved = submit(EXPIRED.toDraft().copy(id = null, start = null, end = NOW + HOUR))

            undo(SilenceChange(PROFILE, saved, EXPIRED))

            assertEquals(List(2) { SilenceState.EXPIRED }, silences.silences.map { it.state })
        }

    @Test
    fun `the undo of an end keeps the start of a silence that did not start`() =
        runTest {
            val pending =
                silence(id = "one", state = SilenceState.PENDING, start = NOW + HOUR, end = NOW + HOUR.multipliedBy(2))
            silences.silences += pending

            val change = (actions.expire(PROFILE, pending) as Outcome.Success).value
            undo(change)

            assertEquals(listOf(pending.toDraft().copy(id = null)), silences.saved)
        }

    @Test
    fun `the undo of an extension ends the silence if its earlier end is over`() =
        runTest {
            val before = silence("one", end = NOW)
            silences.silences += before.copy(end = NOW + HOUR)

            undo(SilenceChange(PROFILE, saved = before.id, before = before))

            assertEquals(listOf(SilenceState.EXPIRED), silences.silences.map { it.state })
        }

    @Test
    fun `the undo restores a silence of many alerts without another unlock`() =
        runTest {
            val before = silence("one")
            silences.silences += before.copy(end = NOW + HOUR.multipliedBy(5))
            screens.source.alerts += List(11) { alert("DiskFull", instance = "node-$it") }
            screens.appLock.enabled.value = true
            screens.unlock.result = UnlockResult.Dismissed

            undo(SilenceChange(PROFILE, saved = before.id, before = before))

            assertEquals(listOf(before), silences.silences)
        }

    @Test
    fun `a failed undo ends nothing`() =
        runTest {
            silences.silences += silence("new")
            silences.error = StackError.Unreachable
            val change = SilenceChange(PROFILE, saved = SilenceId("new"), before = silence("one"))

            assertEquals(Outcome.Failure(StackError.Unreachable), actions.undo(change))
            assertEquals(listOf(SilenceState.ACTIVE), silences.silences.map { it.state })
        }

    /** The first undo made the old silence again and then lost the connection, so the user taps Undo again. */
    @Test
    fun `a second undo after a failed end makes no second copy of the old silence`() =
        runTest {
            val before = silence("one")
            silences.silences += before
            val change = SilenceChange(PROFILE, submit(before.toDraft().copy(matchers = listOf(NODES))), before)
            silences.expireError = StackError.Unreachable
            assertEquals(Outcome.Failure(StackError.Unreachable), actions.undo(change))

            silences.expireError = null
            undo(change)

            val active = silences.silences.filter { it.state == SilenceState.ACTIVE }
            assertEquals(listOf(before.matchers), active.map { it.matchers })
        }

    /** The start is the only difference, and the silence of the action must not count as the old one. */
    @Test
    fun `the undo of a new start restores the old silence`() =
        runTest {
            val before = silence("one")
            val new = before.copy(id = SilenceId("two"), start = NOW + HOUR, state = SilenceState.PENDING)
            silences.silences += listOf(before.copy(state = SilenceState.EXPIRED), new)

            undo(SilenceChange(PROFILE, saved = new.id, before = before))

            val active = silences.silences.single { it.state != SilenceState.EXPIRED }
            assertEquals(before.matchers to before.end, active.matchers to active.end)
        }

    private suspend fun submit(draft: SilenceDraft): SilenceId {
        val answer =
            actions.submit(
                profile = PROFILE,
                draft = draft,
                isConfirmed = false,
                write = SilenceProblem.Write.SAVE,
            ) as Outcome.Success
        return (answer.value as Submission.Saved).id
    }

    private suspend fun undo(change: SilenceChange) = assertEquals(Outcome.Success(Unit), actions.undo(change))
}
