package org.dr460nf1r3.dragoneye.core.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The function `waitFor` of `testing:screens`, without which the answer of another thread is lost at random. */
@RunWith(RobolectricTestRunner::class)
class WaitingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a condition that does not look at the screen lets the main thread run`() {
        var hasRun = false
        Handler(Looper.getMainLooper()).post { hasRun = true }

        compose.waitFor("the main thread does not run") { hasRun }
    }
}
