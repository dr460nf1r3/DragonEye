package org.dr460nf1r3.dragoneye.feature.settings.relay

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.RELAY_URL
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.captureForm
import org.dr460nf1r3.dragoneye.feature.settings.form.problems
import org.dr460nf1r3.dragoneye.feature.settings.form.toForm
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG = "w400dp-h1590dp-notnight-xhdpi"
private const val LONG_AT_NIGHT = "w400dp-h1590dp-night-xhdpi"

/** The height shows the whole form without scrolling. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RelayFieldsScreenshotTest {
    private val withoutRelay = HOME.copy(login = LoginMethod.Password).toForm()
    private val withRelay = withoutRelay.copy(relayUrl = RELAY_URL)
    private val saved = ProfileFormState.Editing(withRelay, isNew = false, relay = RelayState.Kept())
    private val refused = ProfileFormState.Editing(withRelay, isNew = false, relay = RelayProblem.RefusedToken)
    private val notSaved = saved.copy(relay = RelayProblem.TokenNotSaved(StackError.StorageFailed))

    @Test
    @Config(qualifiers = LONG)
    fun `no relay`() = captureForm("Relay_empty_light", ProfileFormState.Editing(withoutRelay, isNew = false))

    @Test
    @Config(qualifiers = LONG)
    fun `saved token`() = captureForm("Relay_saved_light", saved)

    @Test
    @Config(qualifiers = LONG_AT_NIGHT)
    fun `saved token at night`() = captureForm("Relay_saved_dark", saved)

    @Test
    @DocumentationImage
    @Config(qualifiers = LONG_AT_NIGHT)
    fun `token of a user`() = captureForm("Relay_user", saved.copy(relay = RelayState.Kept(SAMPLE_ACCOUNT)))

    @Test
    @Config(qualifiers = LONG_AT_NIGHT)
    fun `shared token at night`() =
        captureForm("Relay_shared_dark", saved.copy(relay = RelayState.Kept(SAMPLE_ACCOUNT.copy(isShared = true))))

    @Test
    @Config(qualifiers = LONG)
    fun `address of Grafana`() {
        val form = withoutRelay.copy(relayUrl = withoutRelay.grafanaUrl)
        captureForm("Relay_wrong_url_light", ProfileFormState.Editing(form, isNew = false, form.problems()))
    }

    @Test
    @Config(qualifiers = LONG)
    fun `refused token`() = captureForm("Relay_refused_light", refused)

    @Test
    @Config(qualifiers = LONG_AT_NIGHT)
    fun `refused token at night`() = captureForm("Relay_refused_dark", refused)

    @Test
    @Config(qualifiers = "w400dp-h2810dp-notnight-xhdpi", fontScale = 2f)
    fun `refused token with large text`() = captureForm("Relay_refused_large_text", refused)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1660dp-night-xhdpi")
    fun `refused token in German`() = captureForm("Relay_refused_german", refused)

    @Test
    @Config(qualifiers = LONG)
    fun `token that is not saved`() = captureForm("Relay_not_saved_light", notSaved, relayToken = "0123456789abcdef")

    @Test
    @Config(qualifiers = LONG)
    fun `token to enter again`() = captureForm("Relay_enter_again_light", notSaved)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1660dp-night-xhdpi")
    fun `token to enter again in German`() = captureForm("Relay_enter_again_german", notSaved)

    @Test
    @Config(qualifiers = LONG)
    fun `relay without an answer`() =
        captureForm("Relay_unreachable_light", saved.copy(relay = RelayProblem.Failed(StackError.Unreachable)))
}
