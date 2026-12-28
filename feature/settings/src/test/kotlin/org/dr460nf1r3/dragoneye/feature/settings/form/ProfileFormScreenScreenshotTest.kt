package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileFormScreenScreenshotTest {
    private val empty = ProfileForm()

    @Test
    @Config(qualifiers = PHONE)
    fun `new profile with problems`() =
        captureForm("ProfileForm_light", ProfileFormState.Editing(empty, isNew = true, empty.problems()))

    @Test
    @Config(qualifiers = "w400dp-h1530dp-notnight-xhdpi")
    fun `new profile before it is saved`() =
        captureForm("ProfileForm_filled_light", ProfileFormState.Editing(HOME.toForm(), isNew = true))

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
    @Config(qualifiers = "w400dp-h2140dp-notnight-xhdpi")
    fun `advanced settings with a problem`() {
        val audience = FormParameter(name = "audience", value = "grafana")
        val oidc = HOME.toForm().oidc.copy(scopes = "profile", parameters = listOf(audience))
        val form = HOME.toForm().copy(oidc = oidc)
        captureForm("ProfileForm_advanced_light", ProfileFormState.Editing(form, isNew = false, form.problems()))
    }

    @Test
    @Config(qualifiers = "w900dp-h1530dp-notnight-xhdpi")
    fun `new profile in a wide window`() =
        captureForm("ProfileForm_wide", ProfileFormState.Editing(HOME.toForm(), isNew = true))
}
