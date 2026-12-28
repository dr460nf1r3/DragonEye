package org.dr460nf1r3.dragoneye.core.device.settings

import android.app.UiModeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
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

            assertEquals(Outcome.Success(Unit), open().update { chosen })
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
                    settings.update { it.copy(mode = mode) }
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

            val answer = open(File(folder.root, "file")).update { it.copy(mode = ThemeMode.DARK) }

            assertEquals(Outcome.Failure(StackError.StorageFailed), answer)
            assertEquals(UiModeManager.MODE_NIGHT_NO, nightMode.applicationNightMode())
        }

    private fun open(directory: File = folder.root): FileAppearanceSettings =
        FileAppearanceSettings(
            SettingsFiles(directory, CoroutineScope(process), FakeLogger()).appearance(),
            FakeLogger(),
            application::applyNightMode,
        )

    private fun UiModeManager.applicationNightMode(): Int = shadowOf(this).applicationNightMode
}
