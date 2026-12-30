package org.dr460nf1r3.dragoneye.backup

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.core.net.toUri
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.FakeKeystore
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.ByteArrayOutputStream

private const val PASSWORD = "a long password" // trufflehog:ignore
private val FILE = "content://files.example/backup.dragoneye".toUri()

/** The real screens, stores and encryption. Only the file picker is not the one of Android. */
@RunWith(RobolectricTestRunner::class)
class BackupAndRestoreTest {
    @get:Rule(order = 0)
    val keystore = FakeKeystore()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val file = ByteArrayOutputStream()
    private val profiles by lazy {
        EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application).profiles()
    }

    @Test
    fun `an encrypted backup brings a deleted profile back`() {
        app.addProfile()
        val saved = activeProfile()
        createBackup()
        assertEquals("the file has a readable name", false, "grafana.example" in file.toString())

        runBlocking { profiles.delete(checkNotNull(saved).id) }
        restoreBackup()

        app.waitFor(hasText("Backup restored"), "the start screen does not tell of the restore")
        val restored = activeProfile()
        assertNotEquals("the profile has its old ID", saved?.id, restored?.id)
        assertEquals(saved, restored?.copy(id = checkNotNull(saved).id))
    }

    private fun createBackup() {
        shadowOf(compose.activity.contentResolver).registerOutputStreamSupplier(FILE) { file }
        openSettings("Create a backup")
        typePassword("Password")
        typePassword("Repeat the password")
        compose.onNodeWithText("Choose a place").performScrollTo().performClick()
        choose(Intent.ACTION_CREATE_DOCUMENT)
        app.waitFor(hasText("Backup saved"), "the backup is not written")
    }

    private fun restoreBackup() {
        shadowOf(compose.activity.contentResolver).registerInputStreamSupplier(FILE) {
            file.toByteArray().inputStream()
        }
        openSettings("Restore a backup")
        choose(Intent.ACTION_OPEN_DOCUMENT)
        typePassword("Password")
        compose.onNodeWithText("Open the backup").performScrollTo().performClick()
        app.waitFor(hasText("Replace and restore"), "the backup does not open")
        compose.onNodeWithText("Replace and restore").performScrollTo().performClick()
    }

    private fun openSettings(row: String) {
        app.show(SettingsKey)
        app.waitFor(hasScrollToNodeAction(), "the settings do not open")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(row))
        compose.onNodeWithText(row).performClick()
    }

    private fun typePassword(field: String) {
        val matcher: SemanticsMatcher = hasSetTextAction() and hasText(field)
        app.waitFor(matcher, "$field is not there")
        compose.onNode(matcher).performScrollTo().performTextInput(PASSWORD)
    }

    private fun choose(action: String) {
        val activity = shadowOf(compose.activity)
        var picker: Intent? = null
        compose.waitFor("the file picker does not open") {
            picker = activity.nextStartedActivity ?: picker
            picker?.action == action
        }
        compose.runOnUiThread {
            activity.receiveResult(picker, Activity.RESULT_OK, Intent().setData(FILE))
        }
    }

    private fun activeProfile(): Profile? = runBlocking { profiles.active.first() }
}
