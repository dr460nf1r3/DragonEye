package org.dr460nf1r3.dragoneye.feature.silences.template

import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.feature.silences.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val OTHER = PROFILE.copy(id = ProfileId("other"))

class TemplateListViewModelTest {
    @get:Rule
    val main = MainDispatcher(UnconfinedTestDispatcher())

    private val screens = ScreenEnvironment(profiles = FakeProfileStore(PROFILE, OTHER))

    @Test
    fun `the list has the templates of the active profile`() =
        runTest(UnconfinedTestDispatcher()) {
            screens.sessions.setState(OTHER.id, SIGNED_IN)
            screens.templates.update(PROFILE.id) { it.with(REBOOT) }
            val viewModel = open()
            assertEquals(listOf(REBOOT), viewModel.state.value.templates)

            screens.profiles.activate(OTHER.id)

            assertEquals(emptyList<Any>(), viewModel.state.value.templates)
        }

    @Test
    fun `a template that cannot be deleted stays with the reason`() =
        runTest(UnconfinedTestDispatcher()) {
            screens.templates.update(PROFILE.id) { it.with(REBOOT) }
            val viewModel = open()

            screens.templates.error = StackError.StorageFailed
            viewModel.delete(REBOOT)
            assertEquals(TemplateListState(listOf(REBOOT), StackError.StorageFailed), viewModel.state.value)

            screens.templates.error = null
            viewModel.delete(REBOOT)
            assertEquals(TemplateListState(), viewModel.state.value)
        }

    @Test
    fun `a deletion without a profile says so`() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = open(ScreenEnvironment(profiles = FakeProfileStore()))

            viewModel.delete(REBOOT)

            assertEquals(StackError.SignedOut, viewModel.state.value.error)
        }

    private fun TestScope.open(screens: ScreenEnvironment = this@TemplateListViewModelTest.screens) =
        screens.templateList().also { viewModel -> viewModel.state.launchIn(backgroundScope) }
}
