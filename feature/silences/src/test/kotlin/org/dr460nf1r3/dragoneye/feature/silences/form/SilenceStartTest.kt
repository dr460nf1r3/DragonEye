package org.dr460nf1r3.dragoneye.feature.silences.form

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceListState
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class SilenceStartTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val clock = FakeClock(NOW)
    private val silences = FakeSilenceControl()
    private val screens = ScreenEnvironment(silences = silences, clock = clock)
    private val tonight = NOW + HOUR.multipliedBy(12)
    private val pending = silence(id = "soon", state = SilenceState.PENDING, start = tonight, end = tonight + HOUR)

    @Test
    fun `a new silence with a later start is pending until then`() =
        runTest {
            val form = filled()

            form.start(tonight)
            form.save()

            val sections =
                (screens.list().state.first { it is SilenceListState.Content } as SilenceListState.Content).sections
            assertEquals(listOf(SilenceState.PENDING), sections.map { it.state })
            assertEquals(
                tonight to tonight + HOUR,
                sections
                    .single()
                    .silences
                    .single()
                    .times(),
            )
            assertEquals(tonight, (form.state.value as SilenceFormState.Saved).start)
        }

    @Test
    fun `a duration counts from the start and follows it`() {
        val form = filled()

        form.start(tonight)
        assertEquals(tonight + HOUR, form.editing().form.end)
        form.endAfter(SilencePeriod.FOUR_HOURS)
        assertEquals(tonight + HOUR.multipliedBy(4), form.editing().form.end)
        form.start(null)
        assertEquals(NOW + HOUR.multipliedBy(4), form.editing().form.end)
    }

    @Test
    fun `a chosen end stays when the start changes`() {
        val form = filled()
        form.change(form.editing().form.copy(end = tonight, minutes = null))

        form.start(tonight - HOUR)
        assertEquals(tonight, form.editing().form.end)
        form.start(tonight)
        form.save()

        assertEquals(setOf(SilenceProblem.ENDS_TOO_EARLY), form.editing().problems)
        assertTrue(silences.saved.isEmpty())
    }

    @Test
    fun `now is the time of the save`() {
        val form = filled()

        clock.pass(Duration.ofMinutes(20))
        form.save()

        val draft = silences.saved.single()
        assertEquals(null to NOW + Duration.ofMinutes(80), draft.start to draft.end)
    }

    @Test
    fun `a start that passed while the form was open is a problem until it changes`() {
        val form = filled()
        form.start(NOW + Duration.ofMinutes(5))

        clock.pass(Duration.ofMinutes(10))
        form.save()
        assertEquals(setOf(SilenceProblem.STARTS_TOO_EARLY), form.editing().problems)
        assertTrue(silences.saved.isEmpty())

        form.start(tonight)
        assertEquals(emptySet<SilenceProblem>(), form.editing().problems)
    }

    @Test
    fun `the undo restores the start of a pending silence`() {
        listOf(tonight + HOUR.multipliedBy(24), NOW + HOUR, null).forEach { start ->
            silences.silences.clear()
            silences.silences += pending
            val form = edit()

            form.start(start)
            form.endAfter(SilencePeriod.ONE_HOUR)
            form.save()
            assertEquals((start ?: NOW) + HOUR, current().end)
            form.undo()

            assertEquals(SilenceFormState.Undone, form.state.value)
            assertEquals(pending.times() to SilenceState.PENDING, current().times() to current().state)
        }
    }

    @Test
    fun `a pending silence that starts now gets a new ID`() {
        silences.silences += pending
        val form = edit()
        assertFalse(form.editing().hasStarted)

        form.start(null)
        form.save()

        assertEquals(1, silences.silences.count { it.state == SilenceState.ACTIVE })
        assertEquals(SilenceState.EXPIRED, silences.silences.single { it.id == pending.id }.state)
    }

    @Test
    fun `a pending silence that began while the form was open can still get another comment`() {
        silences.silences += pending
        val form = edit()

        clock.pass(Duration.ofHours(12) + Duration.ofMinutes(5))
        silences.silences.replaceAll { it.copy(state = SilenceState.ACTIVE) }
        form.change(form.editing().form.copy(comment = "Longer"))
        form.save()

        assertEquals(pending.copy(comment = "Longer", state = SilenceState.ACTIVE), silences.silences.single())
    }

    @Test
    fun `an active silence keeps its start`() {
        val active = silence("soon")
        silences.silences += active
        val form = edit()

        assertTrue(form.editing().hasStarted)
        form.endAfter(SilencePeriod.FOUR_HOURS)
        form.save()

        assertEquals(active.copy(end = NOW + HOUR.multipliedBy(4)), silences.silences.single())
    }

    private fun edit() = screens.form(SilenceFormKey(silence = "soon"))

    private fun filled() =
        screens.form().apply { change(editing().form.copy(matchers = listOf(DISK), comment = "Disk swap")) }

    private fun current() = silences.silences.single { it.state != SilenceState.EXPIRED }

    private fun Silence.times() = start to end

    private fun SilenceFormViewModel.start(start: Instant?) = change(editing().form.copy(start = start))

    private fun SilenceFormViewModel.editing() = state.value as SilenceFormState.Editing
}
