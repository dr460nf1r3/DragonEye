package org.dr460nf1r3.dragoneye.core.ui.theme

import android.provider.Settings
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MotionPreferenceTest {
    @get:Rule
    val compose = createComposeRule()

    private var isMotionRemoved = false

    @Test
    fun `follows the setting while the app is open`() {
        setDurationScale(1f)
        compose.setContent { isMotionRemoved = rememberIsMotionRemoved() }
        assertEquals(false, compose.runOnIdle { isMotionRemoved })

        setDurationScale(0f)
        assertEquals(true, compose.runOnIdle { isMotionRemoved })

        setDurationScale(10f)
        assertEquals(false, compose.runOnIdle { isMotionRemoved })
    }

    // Android tells the observers of the setting itself, but Robolectric does not.
    private fun setDurationScale(scale: Float) {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        resolver.notifyChange(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), null)
    }
}
