package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileFormScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val empty = ProfileForm()

    @Test
    @Config(qualifiers = PHONE)
    fun `new profile with problems`() =
        captureForm("ProfileForm_light", ProfileFormState.Editing(empty, isNew = true, empty.problems()))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1530dp-night-xhdpi")
    fun `new profile before it is saved`() =
        captureForm("ProfileForm_filled", ProfileFormState.Editing(HOME.toForm(), isNew = true))

    @Test
    @Config(qualifiers = PHONE)
    fun `a change that the phone cannot write`() =
        captureForm(
            "ProfileForm_not_saved",
            ProfileFormState.Editing(HOME.toForm(), isNew = false, storageProblem = StackError.StorageFailed),
        )

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun `known profile with trusted user certificates`() {
        val form = HOME.toForm().copy(areUserCertificatesTrusted = true)
        captureForm("ProfileForm_dark", ProfileFormState.Editing(form, isNew = false))
    }

    @Test
    @Config(qualifiers = "w400dp-h2350dp-notnight-xhdpi")
    fun `advanced settings with a problem`() {
        val audience = FormParameter(name = "audience", value = "grafana")
        val oidc = HOME.toForm().oidc.copy(scopes = "profile", parameters = listOf(audience))
        val form = HOME.toForm().copy(oidc = oidc)
        captureForm("ProfileForm_advanced_light", ProfileFormState.Editing(form, isNew = false, form.problems()))
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1240dp-night-xhdpi")
    fun `the redirect URI for a provider that refuses the usual one`() {
        val oidc =
            OidcForm(issuer = "https://gitlab.example.org", clientId = "dragoneye", redirect = RedirectUri.DOUBLE_SLASH)
        val state = ProfileFormState.Editing(HOME.toForm().copy(oidc = oidc), isNew = true)
        compose.setContent {
            Themed { ProfileFormScreen(state, ProfileFormActions(onBack = {}), relayToken = TextFieldState()) }
        }
        compose.onNodeWithText("Advanced").performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture("ProfileForm_redirect_dark")
    }

    @Test
    @Config(qualifiers = "w900dp-h1530dp-notnight-xhdpi")
    fun `new profile in a wide window`() =
        captureForm("ProfileForm_wide", ProfileFormState.Editing(HOME.toForm(), isNew = true))
}
