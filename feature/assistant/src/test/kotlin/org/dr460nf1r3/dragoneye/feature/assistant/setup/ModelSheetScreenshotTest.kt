package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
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
class ModelSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun known() = sheet("Models_dark", ModelList.Known(listOf("claude-haiku-5", "claude-opus-5-6", "claude-sonnet-5")))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun loading() = sheet("Models_loading", list = null)

    @Test
    @DocumentationImage
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun `a server without a list`() =
        sheet("Models_failed_german", ModelList.Failed(ModelFailure.NotFound(message = null)))

    private fun sheet(
        name: String,
        list: ModelList?,
    ) = compose.windowPicture(name) {
        ModelSheet(list = list, chosen = "claude-opus-5-6", onChoose = {}, onDismiss = {})
    }
}
