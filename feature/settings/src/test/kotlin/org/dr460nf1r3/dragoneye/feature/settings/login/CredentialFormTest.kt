package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val EXAMPLE = "correct horse"

@RunWith(RobolectricTestRunner::class)
class CredentialFormTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val submitted = mutableListOf<Credentials>()
    private var isEnabled by mutableStateOf(true)

    @Test
    fun `sends the user name with the password and then forgets the password`() {
        showPasswordForm()
        compose.onNodeWithText("Sign in").assertIsNotEnabled()

        compose.onNodeWithText("User name").performTextInput(" dragon ")
        compose.onNodeWithText("Password").performTextInput(EXAMPLE)
        compose.onNodeWithText("Sign in").performClick()

        val sent = compose.runOnIdle { submitted.single() as Credentials.UserPassword }
        assertEquals("dragon" to EXAMPLE, sent.userName to sent.password)
        compose.onNodeWithText("User name").assertTextContains("dragon", substring = true)
        compose.onNodeWithText("Password").assert(hasTypedText(""))
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
    }

    @Test
    fun `Android never gets the password for the saved state`() {
        showPasswordForm()
        compose.onNodeWithText("User name").performTextInput("dragon")
        compose.onNodeWithText("Password").performTextInput(EXAMPLE)

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("User name").assertTextContains("dragon")
        compose.onNodeWithText("Password").assert(hasTypedText(""))
    }

    @Test
    fun `a password manager can fill the two fields`() {
        showPasswordForm()

        compose.onNodeWithText("User name").assert(hasContentType(ContentType.Username))
        compose.onNodeWithText("Password").assert(hasContentType(ContentType.Password))
    }

    @Test
    fun `the token is hidden until the user wants to see it`() {
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { TokenForm(isEnabled, submitted::add) } }
        compose.onNodeWithText("Service account token").performTextInput("$EXAMPLE ")

        compose.onNodeWithText("Service account token").assert(isObfuscated(true))
        compose.onNodeWithContentDescription("Show the text").performClick()
        compose.onNodeWithText("Service account token").assert(isObfuscated(false))

        compose.onNodeWithText("Sign in").performClick()
        assertEquals(EXAMPLE, compose.runOnIdle { (submitted.single() as Credentials.ServiceAccountToken).token })
    }

    @Test
    fun `the user cannot send a second time while Grafana checks`() {
        showPasswordForm()
        compose.onNodeWithText("User name").performTextInput("dragon")
        compose.onNodeWithText("Password").performTextInput(EXAMPLE)

        compose.runOnIdle { isEnabled = false }

        compose.onNodeWithText("Sign in").assertIsNotEnabled()
    }

    private fun showPasswordForm() =
        restoration.setContent {
            DragonEyeTheme(isMotionRemoved = true) { PasswordForm(isEnabled, submitted::add) }
        }

    private fun hasTypedText(text: String) =
        SemanticsMatcher("has the typed text '$text'") {
            it.config[SemanticsProperties.InputText].text == text
        }

    private fun isObfuscated(expected: Boolean) =
        SemanticsMatcher("shows dots: $expected") {
            it.config.getOrElse(SemanticsProperties.IsPasswordObfuscated) { false } == expected
        }

    private fun hasContentType(type: ContentType) = SemanticsMatcher.expectValue(SemanticsProperties.ContentType, type)
}
