package org.dr460nf1r3.dragoneye.feature.silences.form

import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class SilenceFromTemplateTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val screens = ScreenEnvironment()

    @Test
    fun `a silence from a template has its values and the current user`() {
        val form = open()

        form.save()

        val draft = screens.silences.saved.single()
        assertEquals(REBOOT.matchers to REBOOT.comment, draft.matchers to draft.comment)
        assertEquals("Dragon" to NOW + Duration.ofMinutes(30), draft.creator to draft.end)
    }

    @Test
    fun `the time of the template counts from a later start`() {
        val form = open()

        form.change(form.editing().form.copy(start = NOW + HOUR))

        assertEquals(NOW + Duration.ofMinutes(90), form.editing().form.end)
    }

    @Test
    fun `a template that matches many alerts asks before the save`() {
        screens.source.alerts += List(12) { alert("Down$it", instance = "web-1") }
        val form = open()

        form.save()
        assertEquals(12, form.editing().question?.alerts)
        assertEquals(emptyList<Any>(), screens.silences.saved)
        form.confirm()

        assertEquals(1, screens.silences.saved.size)
    }

    @Test
    fun `a template without a comment does not save a silence without one`() {
        val form = screens.form(SilenceFormKey(template = REBOOT.copy(comment = "")))

        form.save()

        assertEquals(setOf(SilenceProblem.NO_COMMENT), form.editing().problems)
    }

    @Test
    fun `the template of a form has what the user typed and the chosen time`() {
        screens.silences.silences += silence("one", start = NOW - HOUR, end = NOW + HOUR)
        val form = screens.form(SilenceFormKey(silence = "one"))
        assertEquals(120, form.template?.minutes)

        form.endAfter(SilencePeriod.FOUR_HOURS)
        form.change(form.editing().form.copy(comment = " New disks "))

        val template = checkNotNull(form.template)
        assertEquals("" to 240, template.name to template.minutes)
        assertEquals(listOf(DISK) to "New disks", template.matchers to template.comment)
    }

    private fun open() = screens.form(SilenceFormKey(template = REBOOT))

    private fun SilenceFormViewModel.editing() = state.value as SilenceFormState.Editing
}
