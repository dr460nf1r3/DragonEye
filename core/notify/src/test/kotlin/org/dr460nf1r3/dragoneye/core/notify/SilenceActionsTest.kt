package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class SilenceActionsTest {
    private val source = FakeAlertSource()
    private val control = FakeSilenceControl()
    private val actions = NotificationActions(source, control, CLOCK) { Outcome.Success("Dragon") }
    private val end = NOW + Duration.ofMinutes(10)
    private val silence = silence("one", end = end)

    @Test
    fun `extends from the end that the silence has now, and not from the one in the notification`() =
        runTest {
            val moved = end + Duration.ofMinutes(20)
            control.silences += silence.copy(end = moved)

            val result = change(SilenceAction.EXTEND_ONE_HOUR)

            assertEquals(ActionResult.Extended(end = moved + Duration.ofHours(1), before = moved), result)
            assertEquals(silence.toDraft().copy(end = moved + Duration.ofHours(1)), control.saved.single())
        }

    @Test
    fun `the second choice extends by four hours`() =
        runTest {
            control.silences += silence

            change(SilenceAction.EXTEND_FOUR_HOURS)

            assertEquals(end + Duration.ofHours(4), control.saved.single().end)
        }

    @Test
    fun `an extension over many alerts needs the app and changes nothing`() =
        runTest {
            control.silences += silence
            source.alerts += List(11) { alert("Disk", severity = "$it") }

            assertEquals(ActionResult.OpenApp, change(SilenceAction.EXTEND_ONE_HOUR))

            assertEquals(emptyList<SilenceDraft>(), control.saved)
        }

    /** Another person can have ended it on purpose, so the extension must not bring it back. */
    @Test
    fun `a silence that is over does not come back`() =
        runTest {
            control.silences += silence.copy(state = SilenceState.EXPIRED)
            assertEquals(ActionResult.SilenceOver, change(SilenceAction.EXTEND_ONE_HOUR))

            control.silences[0] = silence.copy(end = NOW)
            assertEquals(ActionResult.SilenceOver, change(SilenceAction.EXPIRE))

            control.silences.clear()
            assertEquals(ActionResult.SilenceOver, change(SilenceAction.EXTEND_ONE_HOUR))
            assertEquals(emptyList<SilenceDraft>(), control.saved)
        }

    @Test
    fun `ends the silence`() =
        runTest {
            control.silences += silence

            assertEquals(ActionResult.Ended(before = end), change(SilenceAction.EXPIRE))

            assertEquals(SilenceState.EXPIRED, control.silences.single().state)
        }

    @Test
    fun `gives the reason when it cannot read or write`() =
        runTest {
            control.silences += silence
            source.error = StackError.Unreachable
            assertEquals(ActionResult.Failed(StackError.Unreachable), change(SilenceAction.EXTEND_ONE_HOUR))

            control.error = StackError.Forbidden("Viewer")
            SilenceAction.entries.forEach {
                assertEquals(ActionResult.Failed(StackError.Forbidden("Viewer")), change(it))
            }
        }

    /** It covers what it covered before, so many alerts need no confirmation. */
    @Test
    fun `the undo of an extension sets the old end`() =
        runTest {
            control.silences += silence.copy(end = end + Duration.ofHours(1))
            source.alerts += List(11) { alert("Disk", severity = "$it") }

            assertEquals(ActionResult.TakenBack, actions.restore(SAMPLE_PROFILE, silence.id, end))

            assertEquals(silence.toDraft(), control.saved.single())
        }

    /** Alertmanager does not start an ended silence again. The notification goes, because the copy has another ID. */
    @Test
    fun `the undo of an end makes a copy with the old end`() =
        runTest {
            control.silences += silence.copy(state = SilenceState.EXPIRED, end = NOW)

            assertEquals(ActionResult.NothingToDo(), actions.restore(SAMPLE_PROFILE, silence.id, end))

            val copy = control.saved.single()
            assertNull(copy.id)
            assertNull(copy.start)
            assertEquals(end, copy.end)
            assertEquals("Maintenance", copy.comment)
        }

    @Test
    fun `a second undo of an end after a lost answer makes no second copy`() =
        runTest {
            control.silences += silence.copy(state = SilenceState.EXPIRED, end = NOW)
            control.areAnswersLost = true
            actions.restore(SAMPLE_PROFILE, silence.id, end)

            control.areAnswersLost = false
            assertEquals(ActionResult.NothingToDo(), actions.restore(SAMPLE_PROFILE, silence.id, end))

            assertEquals(1, control.silences.count { it.state == SilenceState.ACTIVE })
        }

    @Test
    fun `the undo after the old end leaves no silence`() =
        runTest {
            control.silences += silence.copy(end = NOW + Duration.ofHours(1))

            assertEquals(ActionResult.NothingToDo(), actions.restore(SAMPLE_PROFILE, silence.id, end = NOW))

            assertEquals(SilenceState.EXPIRED, control.silences.single().state)
        }

    @Test
    fun `an undo that fails says why`() =
        runTest {
            assertEquals(
                ActionResult.Failed(StackError.NotFound),
                actions.restore(SAMPLE_PROFILE, SilenceId("gone"), end),
            )
        }

    private suspend fun change(action: SilenceAction) = actions.change(SAMPLE_PROFILE, silence.id, action)
}
