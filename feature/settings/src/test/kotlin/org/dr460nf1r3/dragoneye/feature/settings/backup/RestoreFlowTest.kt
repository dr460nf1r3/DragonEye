package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.MainScope
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.WelcomeRoute
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsBench
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsRouteOf
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateBench
import org.dr460nf1r3.dragoneye.feature.settings.update.startNotice
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SampleBackup
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RestoreFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val bench =
        BackupBench(MainScope(), FakeProfileStore(HOME, WORK)).apply { files.files[PLACE] = byteArrayOf(1) }
    private val picker = FilePicker(bench.files)
    private var endings = 0

    /** An app can give a backup each type, so a filter would hide it. */
    @Test
    fun `the picker shows each file`() {
        chooseInSettings()

        assertEquals(listOf<Any?>(listOf("*/*")), picker.requests)
    }

    @Test
    fun `the user restores an encrypted backup`() {
        bench.backups.password = "secret"
        chooseInSettings()

        type("wrong")
        tap("Open the backup")
        compose.onNodeWithText("The password is wrong, or the file is damaged").assertExists()
        type("secret")
        tap("Open the backup")

        compose.onNodeWithText("Homelab").assertExists()
        compose.onNodeWithText("Without login").assertExists()
        compose.onNodeWithText("This replaces the 2 profiles", substring = true).assertExists()
        assertEquals(emptyList<Any>(), bench.backups.restored)

        tap("Replace and restore")
        assertEquals(1, bench.backups.restored.size)
        compose.onNodeWithText("The app now has the 3 profiles", substring = true).assertIsDisplayed()
        tap("Done")
        compose.onNodeWithText("Backup restored").assertDoesNotExist()
    }

    @Test
    fun `after a wrong file the user chooses another one`() {
        bench.backups.problem = OpenedBackup.Unreadable
        chooseInSettings()
        compose.onNodeWithText("Not a backup").assertIsDisplayed()

        bench.backups.problem = null
        tap("Choose another file")

        compose.onNodeWithText("Replace and restore").assertExists()
    }

    @Test
    fun `a failed restore says that nothing changed`() {
        chooseInSettings()
        bench.backups.error = StackError.StorageFailed

        tap("Replace and restore")

        compose.onNodeWithText("Nothing changed", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a restore on the welcome page ends the onboarding`() {
        chooseOnWelcomePage()
        compose.onNodeWithText("Replace and restore").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(1, endings)
    }

    @Test
    fun `a backup without a profile leaves the user on the welcome page and says why`() {
        bench.backups.backup = SampleBackup(profiles = emptyList())
        chooseOnWelcomePage()
        tap("Replace and restore")

        compose.onNodeWithText("The backup had no profile", substring = true).assertIsDisplayed()
        tap("Done")
        compose.onNodeWithText("Get started").assertIsDisplayed()
        assertEquals(0, endings)
    }

    /** The app closes the settings with their sheet, so this card is all that the user sees of the end. */
    @Test
    fun `the start screen tells of the restore until the user closes the card`() {
        val restored = RestoredViewModel(bench.run)
        val updates = UpdateBench().viewModel()
        bench.run.start(SampleBackup())
        compose.setContent { startNotice(updates, restored)?.card() }
        compose.onNodeWithText("Backup restored").assertIsDisplayed()

        compose.onNodeWithText("Close").performClick()

        compose.onNodeWithText("Backup restored").assertDoesNotExist()
    }

    private fun chooseInSettings() {
        val settings = SettingsBench(backup = bench)
        compose.setContent { PhoneWith(picker) { SettingsRouteOf(settings) } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Restore a backup"))
        compose.onNodeWithText("Restore a backup").performClick()
        compose.waitForIdle()
    }

    private fun chooseOnWelcomePage() {
        val restore = bench.restore()
        compose.setContent {
            PhoneWith(picker) { WelcomeRoute(onStart = {}, onLeave = { endings++ }, restore = restore) }
        }
        compose.onNodeWithText("Restore a backup").performClick()
        compose.waitForIdle()
    }

    private fun type(password: String) {
        compose.onNode(hasText("Password") and hasSetTextAction()).performTextInput(password)
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }
}
