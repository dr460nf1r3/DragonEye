package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.ui.permission.LocalNetworkDialog
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LocalNetworkDialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun phone() = explanation("ProfileForm_local_network")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = explanation("ProfileForm_local_network_german")

    private fun explanation(name: String) =
        compose.windowPicture(name) { LocalNetworkDialog(host = "grafana.local", onAnswer = {}) }
}
