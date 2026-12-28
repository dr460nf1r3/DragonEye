package org.dr460nf1r3.dragoneye.feature.settings.offline

import app.cash.turbine.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SavedDataViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val store = FakeOfflineStore()
    private val kept = FakeKeptStore()
    private val writer = KeptWriter(kept, CoroutineScope(UnconfinedTestDispatcher())) { store.enabled.value }
    private val viewModel = SavedDataViewModel(store, kept, writer)

    @Test
    fun `shows the size after each visit of the screen`() =
        runTest {
            viewModel.state.test {
                assertEquals(SavedData(isOn = true, size = 0), awaitItem() ?: awaitItem())
                keep()
                viewModel.measure()

                assertEquals(SavedData(isOn = true, size = kept.size()), awaitItem())
            }
        }

    @Test
    fun `off deletes the data`() =
        runTest {
            keep()
            viewModel.setOn(false)

            assertEquals(SavedData(isOn = false, size = 0), saved())
        }

    @Test
    fun `the button deletes the data and leaves the switch`() =
        runTest {
            keep()
            viewModel.delete()

            assertEquals(SavedData(isOn = true, size = 0), saved())
        }

    @Test
    fun `a phone that cannot save the choice keeps the data`() =
        runTest {
            keep()
            store.error = StackError.StorageFailed
            viewModel.setOn(false)

            assertEquals(true, saved()?.run { isOn && size > 0 })
        }

    private suspend fun keep() = kept.write(HOME, keptText("alerts"))

    private suspend fun saved() = viewModel.state.first { it != null }
}
