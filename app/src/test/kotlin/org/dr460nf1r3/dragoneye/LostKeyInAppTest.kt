package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

private const val ACTION = "Delete encrypted data"

/** The real object graph on a phone that has encrypted files, but no key for them. */
@RunWith(RobolectricTestRunner::class)
class LostKeyInAppTest {
    @get:Rule(order = 0)
    val keystore = FakeKeystore()

    @get:Rule(order = 1)
    val oldFiles =
        object : ExternalResource() {
            override fun before() {
                val files = RuntimeEnvironment.getApplication().noBackupFilesDir
                File(files, "keys").writeText("the key set of the last process")
                File(files, "sealed").mkdirs()
                File(files, "sealed/sessions").writeText("the logins of the last process")
            }
        }

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()
    private val app by lazy { RealScreens(compose) }

    @Before
    fun addProfile() {
        app.save(SAMPLE_PROFILE)
    }

    @Test
    fun `the user deletes the encrypted data and can sign in again at once`() {
        app.show(ProfileKey(SAMPLE_PROFILE.id.value))

        deleteEncryptedData()

        compose.onNodeWithText(ACTION).assertDoesNotExist()
        assertEquals("the profile stays", SAMPLE_PROFILE.id, app.profile())
    }

    @Test
    fun `a busy keystore is no reason to delete something, but its answer that it has no key is one`() {
        keystore.isBusy = true
        app.show(ProfileKey(SAMPLE_PROFILE.id.value))
        app.waitFor(hasText("cannot read the login at the moment", substring = true), "the page has no message")
        compose.onNodeWithText(ACTION).assertDoesNotExist()

        keystore.isBusy = false
        deleteEncryptedData()
    }

    private fun deleteEncryptedData() {
        app.waitFor(hasText(ACTION), "the page offers no way out")
        compose.onNodeWithText(ACTION).performScrollTo().performClick()
        compose.onNodeWithText("Delete").performClick()
        app.waitFor(hasText("Signed out"), "the page still cannot read the login")
    }
}
