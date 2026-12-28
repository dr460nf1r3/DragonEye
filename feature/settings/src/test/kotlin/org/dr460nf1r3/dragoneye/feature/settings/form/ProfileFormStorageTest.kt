package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.NO_RELAY
import org.dr460nf1r3.dragoneye.feature.settings.saveChecks
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The phone has no space, or its Keystore does not answer. */
@RunWith(RobolectricTestRunner::class)
class ProfileFormStorageTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val profiles = FakeProfileStore(HOME)

    @Test
    fun `a change that the phone cannot write stays in the form with the reason`() =
        runTest {
            val viewModel = open(HOME.id.value)
            val form = HOME.toForm().copy(grafanaUrl = "https://other.example")
            viewModel.change(form)
            profiles.error = StackError.StorageFailed

            viewModel.save(relayToken = "")
            val refused = ProfileFormState.Editing(form, isNew = false, storageProblem = StackError.StorageFailed)
            assertEquals(refused, viewModel.state.value)
            assertEquals(listOf(HOME), profiles.profiles.first())

            viewModel.change(form.copy(name = "Lab"))
            assertEquals(null, (viewModel.state.value as ProfileFormState.Editing).storageProblem)
            profiles.error = null
            viewModel.save(relayToken = "")
            assertEquals(listOf("https://other.example"), profiles.profiles.first().map { it.grafanaUrl })
        }

    @Test
    fun `a new profile that the phone cannot write is not added`() =
        runTest {
            profiles.error = StackError.StorageFailed
            val viewModel = open(id = null)
            viewModel.change(HOME.toForm())

            viewModel.save(relayToken = "")

            val state = viewModel.state.value as ProfileFormState.Editing
            assertEquals(StackError.StorageFailed to true, state.storageProblem to state.isNew)
        }

    private fun open(id: String?) =
        ProfileFormViewModel(
            id = id,
            profiles = profiles,
            sessions = FakeSessions(),
            relay = NO_RELAY,
            checks = saveChecks(),
            savedState = SavedStateHandle(),
        )
}
