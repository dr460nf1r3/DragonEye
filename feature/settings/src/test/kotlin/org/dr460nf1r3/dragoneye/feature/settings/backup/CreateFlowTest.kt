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
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsBench
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsRouteOf
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CreateFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val bench = BackupBench(MainScope(), FakeProfileStore(HOME, WORK))
    private val picker = FilePicker(bench.files)

    @Test
    fun `the user makes an encrypted backup`() {
        openSheet()
        compose.onNodeWithText("The file has 2 profiles", substring = true).assertIsDisplayed()

        type(label = "Password", text = "secret")
        type(label = "Repeat the password", text = "secret")
        tap("Choose a place")

        assertEquals(listOf<String?>("secret"), bench.backups.created)
        assertEquals(listOf<Any?>("dragoneye-2026-12-30.dragoneye"), picker.requests)
        assertArrayEquals(bench.backups.file, bench.files.files[PLACE])
        compose.onNodeWithText("Backup saved").assertIsDisplayed()

        tap("Done")
        compose.onNodeWithText("Backup saved").assertDoesNotExist()
    }

    @Test
    fun `a wrong repetition or an empty password makes no backup`() {
        openSheet()
        tap("Choose a place")
        compose.onNodeWithText("Enter a password").assertExists()

        type(label = "Password", text = "secret")
        type(label = "Repeat the password", text = "secrex")
        tap("Choose a place")
        compose.onNodeWithText("The passwords are different").assertExists()

        assertEquals(emptyList<String?>(), bench.backups.created)
    }

    @Test
    fun `a backup without a password needs one more confirmation`() {
        openSheet()
        compose.onNodeWithText("Encrypt with a password").performClick()
        compose.onNodeWithText("The file is not protected").assertExists()

        tap("Choose a place")
        assertEquals(emptyList<String?>(), bench.backups.created)
        compose.onNodeWithText("Create it without a password?").assertIsDisplayed()

        tap("Use a password")
        compose.onNodeWithText("Repeat the password").assertExists()

        compose.onNodeWithText("Encrypt with a password").performClick()
        tap("Choose a place")
        tap("Create without a password")
        assertEquals(listOf<String?>(null), bench.backups.created)
        compose.onNodeWithText("The file has no password", substring = true).assertIsDisplayed()
    }

    /** The password is gone by then, so the user must not start again. */
    @Test
    fun `the finished backup stays when the user closes the picker`() {
        picker.choice = null
        openSheet()
        type(label = "Password", text = "secret")
        type(label = "Repeat the password", text = "secret")
        tap("Choose a place")

        compose.onNodeWithText("The backup is ready", substring = true).assertIsDisplayed()
        assertEquals(1, picker.requests.size)

        picker.choice = PLACE
        tap("Choose a place")
        compose.onNodeWithText("Backup saved").assertIsDisplayed()
        assertEquals(1, bench.backups.created.size)
    }

    @Test
    fun `a refused unlock keeps the typed passwords`() {
        bench.lock.enabled.value = true
        bench.unlock.result = UnlockResult.Dismissed
        openSheet()
        type(label = "Password", text = "secret")
        type(label = "Repeat the password", text = "secret")
        tap("Choose a place")
        compose.onNodeWithText("Unlock with your fingerprint", substring = true).assertExists()

        bench.unlock.result = UnlockResult.Unlocked
        tap("Choose a place")

        assertEquals(listOf<String?>("secret"), bench.backups.created)
    }

    @Test
    fun `a phone without an app for files says so`() {
        picker.isInstalled = false
        openSheet()
        type(label = "Password", text = "secret")
        type(label = "Repeat the password", text = "secret")
        tap("Choose a place")

        compose.onNodeWithText("This phone has no app that can choose a file.").assertIsDisplayed()
    }

    private fun openSheet() {
        val settings = SettingsBench(backup = bench)
        compose.setContent { PhoneWith(picker) { SettingsRouteOf(settings) } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Create a backup"))
        compose.onNodeWithText("Create a backup").performClick()
        compose.waitForIdle()
    }

    private fun type(
        label: String,
        text: String,
    ) {
        compose.onNode(hasText(label) and hasSetTextAction()).performScrollTo().performTextInput(text)
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }
}
