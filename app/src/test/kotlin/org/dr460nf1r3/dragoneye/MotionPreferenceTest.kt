package org.dr460nf1r3.dragoneye

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MotionPreferenceTest {
    private val resolver = RuntimeEnvironment.getApplication().contentResolver

    @Test
    fun `reports that the user removed animations`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

        assertEquals(true, MotionPreference(resolver).isMotionRemoved())
    }

    @Test
    fun `reports motion for slow and unset animations`() {
        assertEquals(false, MotionPreference(resolver).isMotionRemoved())

        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 10f)

        assertEquals(false, MotionPreference(resolver).isMotionRemoved())
    }
}
