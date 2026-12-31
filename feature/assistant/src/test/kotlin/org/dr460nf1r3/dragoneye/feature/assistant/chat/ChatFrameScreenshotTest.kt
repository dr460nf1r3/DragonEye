package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatFrameScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun sheet() = frame("Chat_sheet")

    @Test
    @Config(qualifiers = WIDE_DARK)
    fun pane() = frame("Chat_wide")

    private fun frame(name: String) =
        compose.windowPicture(name) {
            AtTime(NOW) {
                ChatFrame(ChatPage(chatOf(), TextFieldState(), ChatActions()), onClose = {}) {
                    Box(Modifier.fillMaxSize().padding(MaterialTheme.spacing.screenMargin)) { Text("The screen") }
                }
            }
        }
}
