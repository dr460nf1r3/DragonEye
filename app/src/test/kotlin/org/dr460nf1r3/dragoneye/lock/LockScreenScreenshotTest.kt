package org.dr460nf1r3.dragoneye.lock

import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockScreenScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h860dp-notnight")
    fun light() = capture("LockScreen_light", problem = null)

    @Test
    @Config(qualifiers = "w400dp-h860dp-night")
    fun dark() = capture("LockScreen_no_screen_lock_dark", UnlockResult.NoScreenLock)

    private fun capture(
        name: String,
        problem: UnlockResult?,
    ) = picture(name) { LockScreen(problem = problem, onUnlock = {}, onOpenSettings = {}) }
}
