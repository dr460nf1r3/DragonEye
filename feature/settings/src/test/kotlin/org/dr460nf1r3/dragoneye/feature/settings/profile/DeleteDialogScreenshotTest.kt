package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.feature.settings.HOME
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
class DeleteDialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun phone() = dialog("Delete")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = dialog("Delete_dark")

    @Test
    @Config(qualifiers = PHONE)
    fun `encrypted data`() = keyDialog("Delete_key")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun `encrypted data in German`() = keyDialog("Delete_key_german_dark")

    private fun keyDialog(name: String) =
        compose.windowPicture(name) { ReplaceKeyDialog(onConfirm = {}, onDismiss = {}) }

    private fun dialog(name: String) =
        compose.windowPicture(name) { DeleteDialog(name = HOME.name, onConfirm = {}, onDismiss = {}) }
}
