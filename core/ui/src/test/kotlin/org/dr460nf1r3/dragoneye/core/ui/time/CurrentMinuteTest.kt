package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLooper
import java.time.Duration

/** The minute of a wait does not pass while the phone sleeps, so the age needs these events. */
@RunWith(RobolectricTestRunner::class)
class CurrentMinuteTest {
    @get:Rule
    val compose = createComposeRule()

    private val clock = MovedClock()
    private val screen =
        object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }

    @Test
    fun `the age is correct at once when the user comes back`() {
        show()
        move(Lifecycle.State.CREATED)
        clock.now += Duration.ofMinutes(20)
        move(Lifecycle.State.RESUMED)

        compose.onNodeWithText("Updated 20 minutes ago").assertExists()
    }

    @Test
    fun `the age follows a change of the time of the phone at once`() {
        show()
        clock.now += Duration.ofMinutes(20)
        RuntimeEnvironment.getApplication().sendBroadcast(Intent(Intent.ACTION_TIME_CHANGED))
        ShadowLooper.idleMainLooper()

        compose.onNodeWithText("Updated 20 minutes ago").assertExists()
    }

    private fun show() {
        move(Lifecycle.State.RESUMED)
        val time = DataTime(clock.instant(), isOutdated = false)
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screen) {
                DragonEyeTheme(isMotionRemoved = true) { WithClock(clock) { DataAge(time) } }
            }
        }
        compose.onNodeWithText("Updated just now").assertExists()
    }

    private fun move(state: Lifecycle.State) {
        compose.runOnUiThread { screen.lifecycle.currentState = state }
        compose.waitForIdle()
    }
}
