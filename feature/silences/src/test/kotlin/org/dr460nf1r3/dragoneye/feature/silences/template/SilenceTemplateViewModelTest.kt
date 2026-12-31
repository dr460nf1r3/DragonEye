package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val BACKUP = REBOOT.copy(name = "Backup window", minutes = 120)

@RunWith(RobolectricTestRunner::class)
class SilenceTemplateViewModelTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val screens = ScreenEnvironment()

    @Test
    fun `a new template needs a name and matchers that Alertmanager accepts`() =
        runTest {
            val viewModel = screens.template(SilenceTemplateKey(REBOOT.copy(name = " ", matchers = emptyList())))
            assertEquals(emptySet<TemplateProblem>(), viewModel.state.value.problems)

            viewModel.save()
            val problems = setOf(TemplateProblem.NO_NAME, TemplateProblem.MATCHES_EVERYTHING)
            assertEquals(problems, viewModel.state.value.problems)
            assertEquals(emptyList<Any>(), saved())

            viewModel.change(REBOOT.copy(name = " Reboot web-1 ", comment = ""))
            assertEquals(emptySet<TemplateProblem>(), viewModel.state.value.problems)
            viewModel.save()

            assertTrue(viewModel.state.value.isSaved)
            assertEquals(listOf(REBOOT.copy(comment = "")), saved())
        }

    @Test
    fun `a change takes the place of the template, also with another name`() =
        runTest {
            screens.templates.update(PROFILE.id) { it.with(REBOOT).with(BACKUP) }
            val viewModel = screens.template(SilenceTemplateKey(REBOOT, changed = REBOOT.name))
            val changed = REBOOT.copy(name = "Restart web-1", minutes = 45)

            viewModel.change(changed)
            viewModel.save()

            assertEquals(listOf(BACKUP, changed), saved())
        }

    @Test
    fun `the name of another template is a mistake and replaces nothing`() =
        runTest {
            screens.templates.update(PROFILE.id) { it.with(BACKUP) }
            val viewModel = screens.template(SilenceTemplateKey(REBOOT.copy(name = BACKUP.name)))
            val taken = setOf(TemplateProblem.NAME_IN_USE)

            viewModel.save()
            assertEquals(taken, viewModel.state.value.problems)
            assertEquals(listOf(BACKUP), saved())

            viewModel.change(
                viewModel.state.value.template
                    .copy(comment = "Same name"),
            )
            assertEquals(taken, viewModel.state.value.problems)
            viewModel.change(REBOOT)
            assertEquals(emptySet<TemplateProblem>(), viewModel.state.value.problems)
        }

    @Test
    fun `a full storage keeps the form open with the reason`() =
        runTest {
            screens.templates.error = StackError.StorageFailed
            val viewModel = screens.template(SilenceTemplateKey(REBOOT))

            viewModel.save()

            assertEquals(StackError.StorageFailed, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isSaved || viewModel.state.value.isSaving)
        }

    @Test
    fun `a save without a profile says so and can be repeated`() {
        val viewModel = ScreenEnvironment(profiles = FakeProfileStore()).template(SilenceTemplateKey(REBOOT))

        viewModel.save()

        assertEquals(StackError.SignedOut, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun `the text comes back after the end of the process`() {
        val saved = SavedStateHandle()
        val typed = REBOOT.copy(matchers = listOf(LabelMatcher(name = "job", value = "backup")))
        screens.template(SilenceTemplateKey(REBOOT), saved).change(typed)

        val state = screens.template(SilenceTemplateKey(REBOOT), saved).state.value
        assertEquals(typed, state.template)
    }

    private suspend fun saved(): List<SilenceTemplate> = screens.templates.templates(PROFILE.id).first()
}
