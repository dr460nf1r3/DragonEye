package org.dr460nf1r3.dragoneye.testing.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule

/** Long enough for the work of another thread on a slow machine. The default of Compose is one second. */
internal const val LONGEST_WAIT_MILLIS = 10_000L

/**
 * Waits up to 10 seconds for the [condition], and then fails with the [problem].
 *
 * `waitUntil` of Compose only sleeps between two looks. With Robolectric the main thread is the one of the test, so it
 * stands still unless the condition itself looks at the screen. The answer of a slow disk is then never delivered.
 */
fun ComposeTestRule.waitFor(
    problem: String,
    condition: () -> Boolean,
) {
    waitUntil(conditionDescription = problem, timeoutMillis = LONGEST_WAIT_MILLIS) {
        waitForIdle()
        condition()
    }
}

/** The same for something that happens while the screen is drawn. Robolectric draws no frame by itself. */
fun ComposeTestRule.waitForDrawn(
    problem: String,
    condition: () -> Boolean,
) {
    val canvas = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
    waitFor(problem) {
        onAllNodes(isRoot()).fetchSemanticsNodes().forEach { node ->
            runOnUiThread { (node.root as? ViewRootForTest)?.view?.draw(canvas) }
        }
        condition()
    }
}

/** Waits until a part of the screen has the [sign]. */
fun ComposeTestRule.waitFor(sign: SemanticsMatcher) {
    waitFor("Nothing has this sign: ${sign.description}") { onAllNodes(sign).fetchSemanticsNodes().isNotEmpty() }
}
