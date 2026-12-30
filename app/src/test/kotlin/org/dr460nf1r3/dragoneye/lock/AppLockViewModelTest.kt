package org.dr460nf1r3.dragoneye.lock

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.backup.NO_REPAIR
import org.dr460nf1r3.dragoneye.backup.StartRepair
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppLockViewModelTest {
    @Test
    fun `hides the content until the setting is loaded`() {
        val loading =
            object : AppLockSettings {
                override val enabled: Flow<Boolean> = emptyFlow()

                override suspend fun setEnabled(value: Boolean) = Unit
            }

        assertEquals(LockState.UNKNOWN, AppLockViewModel(loading, NO_REPAIR).state.value)
    }

    @Test
    fun `an enabled lock is closed at the start and opens after the check`() {
        val model = AppLockViewModel(FakeAppLockSettings(isEnabled = true), NO_REPAIR)
        assertEquals(LockState.LOCKED, model.state.value)

        model.unlock()

        assertEquals(LockState.OPEN, model.state.value)
    }

    @Test
    fun `closes again when the app leaves the screen`() {
        val model = AppLockViewModel(FakeAppLockSettings(isEnabled = true), NO_REPAIR)
        model.unlock()

        model.lock()

        assertEquals(LockState.LOCKED, model.state.value)
    }

    @Test
    fun `without the setting the app never locks`() {
        val model = AppLockViewModel(FakeAppLockSettings(isEnabled = false), NO_REPAIR)

        model.lock()

        assertEquals(LockState.OPEN, model.state.value)
    }

    @Test
    fun `turning the setting on locks only after the user leaves`() =
        runTest {
            val settings = FakeAppLockSettings(isEnabled = false)
            val model = AppLockViewModel(settings, NO_REPAIR)

            settings.setEnabled(true)
            assertEquals(LockState.OPEN, model.state.value)

            model.lock()
            assertEquals(LockState.LOCKED, model.state.value)
        }

    /** The process can end after a restore replaced the setting and before the profiles. */
    @Test
    fun `the lock waits for the setting that an unfinished restore gives back`() =
        runTest {
            val storage = CompletableDeferred<Unit>()
            val settings = FakeAppLockSettings(isEnabled = false)
            val repair =
                StartRepair(CoroutineScope(UnconfinedTestDispatcher(testScheduler))) {
                    storage.await()
                    settings.setEnabled(true)
                }
            val model = AppLockViewModel(settings, repair)
            assertEquals(LockState.UNKNOWN, model.state.value)

            storage.complete(Unit)

            assertEquals(LockState.LOCKED, model.state.value)
        }
}
