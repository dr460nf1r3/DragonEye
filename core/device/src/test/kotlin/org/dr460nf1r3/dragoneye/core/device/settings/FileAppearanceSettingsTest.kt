package org.dr460nf1r3.dragoneye.core.device.settings

import android.app.UiModeManager
import androidx.datastore.core.DataStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FileAppearanceSettingsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val application = RuntimeEnvironment.getApplication()
    private val nightMode = application.getSystemService(UiModeManager::class.java)
    private var process = Job()

    @Test
    fun `keeps the choice for the next start and tells Android the mode`() =
        runTest {
            val chosen = Appearance(ThemeColors.BRAND, ThemeMode.DARK)

            open().run {
                val answers = listOf(setMode(ThemeMode.LIGHT), setColors(chosen.colors), setMode(chosen.mode))
                assertEquals(List(3) { Outcome.Success(Unit) }, answers)
            }
            process.cancelAndJoin()
            process = Job()

            assertEquals(chosen, open().appearance.first())
            assertEquals(UiModeManager.MODE_NIGHT_YES, nightMode.applicationNightMode())
        }

    @Test
    fun `each mode has the one of Android`() =
        runTest {
            val settings = open()
            val modes =
                listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).map { mode ->
                    settings.setMode(mode)
                    nightMode.applicationNightMode()
                }

            assertEquals(
                listOf(UiModeManager.MODE_NIGHT_NO, UiModeManager.MODE_NIGHT_YES, UiModeManager.MODE_NIGHT_AUTO),
                modes,
            )
        }

    @Test
    fun `a mode that is not saved does not change the app`() =
        runTest {
            nightMode.setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
            folder.newFile("file")

            val answer = open(File(folder.root, "file")).setMode(ThemeMode.DARK)

            assertEquals(Outcome.Failure(StackError.StorageFailed), answer)
            assertEquals(UiModeManager.MODE_NIGHT_NO, nightMode.applicationNightMode())
        }

    /** Another thread can get its answer first, whether it waits for the write or for a read after it. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `the app gets the stored mode when an answer of the file is late`() =
        runTest {
            val ends =
                listOf(0, 1).map { late ->
                    val file = LateFile(late)
                    val applied = mutableListOf<ThemeMode>()
                    val settings = FileAppearanceSettings(file, FakeLogger(), applied::add)

                    launch { settings.setMode(ThemeMode.DARK) }
                    launch { settings.setMode(ThemeMode.LIGHT) }
                    runCurrent()
                    file.arrival.complete(Unit)
                    runCurrent()

                    applied.last() to file.stored.mode
                }

            assertEquals(List(2) { ThemeMode.LIGHT to ThemeMode.LIGHT }, ends)
        }

    private fun open(directory: File = folder.root): FileAppearanceSettings =
        FileAppearanceSettings(
            SettingsFiles(directory, CoroutineScope(process), FakeLogger()).appearance(),
            FakeLogger(),
            application::applyNightMode,
        )

    private fun UiModeManager.applicationNightMode(): Int = shadowOf(this).applicationNightMode

    /** The answer with the number [late] is the value of its time, but it only comes after the [arrival]. */
    private class LateFile(
        private val late: Int,
    ) : DataStore<Appearance> {
        val arrival = CompletableDeferred<Unit>()
        var stored = Appearance()
            private set
        private var answers = 0

        override val data: Flow<Appearance> = flow { emit(answer()) }

        override suspend fun updateData(transform: suspend (Appearance) -> Appearance): Appearance {
            stored = transform(stored)
            return answer()
        }

        private suspend fun answer(): Appearance {
            val value = stored
            if (answers++ == late) arrival.await()
            return value
        }
    }
}
