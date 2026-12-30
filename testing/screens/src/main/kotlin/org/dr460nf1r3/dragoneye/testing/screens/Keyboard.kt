package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.WindowInsets
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat

/** A phone whose window has one pixel for each dp, for [WithKeyboard]. */
const val PHONE_IN_PIXELS = "w400dp-h860dp-mdpi"

private const val WINDOW = 860
private const val KEYBOARD = 320

/** The [content] on a [PHONE_IN_PIXELS] with an open keyboard, which Robolectric does not have. */
@Composable
fun WithKeyboard(content: @Composable () -> Unit) {
    val insets =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, KEYBOARD))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) { Themed(content = content) }
}

/** The element is not cut off, and the keyboard of [WithKeyboard] does not cover it. */
fun SemanticsNodeInteraction.assertAboveKeyboard() {
    val node: SemanticsNode = fetchSemanticsNode()
    val visible = node.boundsInRoot
    check(visible.bottom <= WINDOW - KEYBOARD) { "$visible is behind the keyboard" }
    check(visible.height >= node.size.height - 1) { "Only ${visible.height} of ${node.size.height} are visible" }
}
