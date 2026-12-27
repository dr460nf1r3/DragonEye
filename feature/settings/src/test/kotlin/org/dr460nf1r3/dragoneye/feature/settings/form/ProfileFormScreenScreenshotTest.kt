package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.PHONE
import org.dr460nf1r3.dragoneye.feature.settings.PHONE_AT_NIGHT
import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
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
        capture("ProfileForm_light", ProfileFormState.Editing(empty, isNew = true, empty.problems()))

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun `known profile with trusted user certificates`() {
        val form = HOME.toForm().copy(areUserCertificatesTrusted = true)
        capture("ProfileForm_dark", ProfileFormState.Editing(form, isNew = false))
    }

    @Test
    @Config(qualifiers = "w400dp-h1900dp-notnight")
    fun `advanced settings with a problem`() {
        val audience = FormParameter(name = "audience", value = "grafana")
        val oidc = HOME.toForm().oidc.copy(scopes = "profile", parameters = listOf(audience))
        val form = HOME.toForm().copy(oidc = oidc)
        capture("ProfileForm_advanced_light", ProfileFormState.Editing(form, isNew = false, form.problems()))
    }

    private fun capture(
        name: String,
        state: ProfileFormState,
    ) = captureScreen(name) { ProfileFormScreen(state = state, onChange = {}, onSave = {}, onBack = {}) }
}
