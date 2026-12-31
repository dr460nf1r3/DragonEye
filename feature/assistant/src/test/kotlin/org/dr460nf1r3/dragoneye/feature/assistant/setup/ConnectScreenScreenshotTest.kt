package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.feature.assistant.SAMPLE_KEY
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val filled = ConnectState.Editing(profile = "Home", form = CLOUD.toForm())

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun setup() = screen("Setup_dark", filled)

    @Test
    @Config(qualifiers = PHONE)
    fun light() = screen("Setup_light", filled)

    @Test
    @DocumentationImage
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = screen("Setup_german", filled)

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1100dp-night-xhdpi")
    fun `a phone that already has connections`() =
        screen(
            "Setup_offered",
            ConnectState.Editing(
                profile = "Work",
                offered = listOf(CLOUD.name(), LOCAL.name()),
                addressProblem = AddressProblem.MISSING,
                isModelMissing = true,
            ),
            key = "",
        )

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun checking() = screen("Setup_checking", filled.copy(step = ConnectStep.Checking))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h960dp-night-xhdpi")
    fun failed() = screen("Setup_failed", filled.copy(failure = ConnectFailure.OfServer(ModelFailure.KeyRefused)))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1000dp-night-xhdpi")
    fun `the local network without its permission`() =
        screen(
            "Setup_local_network",
            filled.copy(form = LOCAL.toForm(), failure = ConnectFailure.OfPhone(StackError.LocalNetworkBlocked)),
            key = "",
        )

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun warning() = screen("Setup_warning", filled.copy(step = ConnectStep.Warning("api.anthropic.com")))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1240dp-night-xhdpi")
    fun advanced() =
        screen(
            "Setup_advanced",
            filled.copy(form = LOCAL.toForm().copy(isBearer = true, areUserCertificatesTrusted = true)),
        ) { compose.press("Advanced") }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun edit() = screen("Setup_edit", filled.copy(isNew = false, hasStoredKey = true), key = "")

    @Test
    @DocumentationImage
    @Config(qualifiers = "w320dp-h1900dp-night-xhdpi", fontScale = 2f)
    fun `large font`() =
        screen("Setup_large_font", filled.copy(failure = ConnectFailure.OfServer(ModelFailure.NoTools)))

    @Test
    @DocumentationImage
    @Config(qualifiers = WIDE_DARK)
    fun wide() = screen("Setup_wide", filled)

    private fun screen(
        name: String,
        state: ConnectState,
        key: String = SAMPLE_KEY,
        act: () -> Unit = {},
    ) {
        compose.setContent {
            Themed {
                ConnectScreen(state = state, key = remember { TextFieldState(key) }, actions = ConnectActions())
            }
        }
        act()
        compose.windowPicture(name)
    }
}
