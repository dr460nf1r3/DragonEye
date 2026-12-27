package org.dr460nf1r3.dragoneye.feature.dashboards

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** Runs the delays of the view models too, for which Compose does not wait. */
internal fun ComposeContentTestRule.settle() {
    repeat(3) {
        waitForIdle()
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
    }
    waitForIdle()
}
