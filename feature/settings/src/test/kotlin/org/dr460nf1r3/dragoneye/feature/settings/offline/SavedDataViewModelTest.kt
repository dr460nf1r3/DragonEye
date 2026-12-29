package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SavedDataViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val store = FakeOfflineStore()
    private val kept = FakeKeptStore()
    private val writer = KeptWriter(kept, CoroutineScope(UnconfinedTestDispatcher()))
    private val left = FakeProfileData()
    private val data = profileDataOf { setOf(left) }
    private val viewModel = SavedDataViewModel(store = store, kept = kept, writer = writer, data = data)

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
    fun `off deletes the data also if the user leaves the screen at once`() =
        runTest {
            val turn = CompletableDeferred<Unit>()
            val slow =
                object : KeptStore by kept {
                    override suspend fun deleteAll(): Outcome<Unit> {
                        turn.await()
                        return kept.deleteAll()
                    }
                }
            keep()
            val writer = KeptWriter(slow, backgroundScope)
            val viewModel = SavedDataViewModel(store = store, kept = slow, writer = writer, data = data)
            viewModel.setOn(false)
            viewModel.viewModelScope.cancel()
            turn.complete(Unit)

            assertEquals(0L, kept.size())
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

    @Test
    fun `data that was not deleted keeps its button and says it until the next attempt works`() =
        runTest {
            keep()
            kept.deletionError = StackError.StorageFailed
            viewModel.delete()
            assertEquals(SavedData(isOn = true, size = kept.size(), hasDeletionFailed = true), saved())

            kept.deletionError = null
            viewModel.delete()
            assertEquals(SavedData(isOn = true, size = 0), saved())
        }

    @Test
    fun `data of a login that ended is named while a store still has it`() =
        runTest {
            left.isFailing = true
            data.end(HOME.id, ProfileEnd.SIGNED_OUT) { Outcome.Success(Unit) }
            assertEquals(true, saved()?.isOldDataLeft)

            left.isFailing = false
            data.repeat()
            assertEquals(false, saved()?.isOldDataLeft)
        }

    private suspend fun keep() = kept.write(HOME, keptText("alerts"))

    private suspend fun saved() = viewModel.state.first { it != null }
}
