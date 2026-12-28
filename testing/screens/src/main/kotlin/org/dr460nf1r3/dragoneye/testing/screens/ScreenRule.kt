package org.dr460nf1r3.dragoneye.testing.screens

import androidx.activity.ComponentDialog
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

private const val ROUNDS = 3

/** Runs the delays of the view models too, for which Compose does not wait. */
fun ComposeContentTestRule.settle() {
    repeat(ROUNDS) {
        waitForIdle()
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
    }
    waitForIdle()
}

fun ComposeContentTestRule.tap(text: String) {
    onNodeWithText(text).performClick()
    settle()
}

/** A click without a touch, because the wave of a touch looks different in each image. */
fun ComposeContentTestRule.press(text: String) {
    onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
    settle()
}

/** Goes back in the open sheet, which has its own window. */
fun ComposeContentTestRule.back() {
    val dialog = ShadowDialog.getLatestDialog() as ComponentDialog
    runOnUiThread { dialog.onBackPressedDispatcher.onBackPressed() }
    settle()
}
