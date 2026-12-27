package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DragonEyeThemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `moves with the expressive scheme`() {
        assertEquals(MotionScheme.expressive().spatialSpec(), themeSpatialSpec(isMotionRemoved = false))
    }

    @Test
    fun `falls back to the standard scheme when the user removed animations`() {
        assertEquals(MotionScheme.standard().spatialSpec(), themeSpatialSpec(isMotionRemoved = true))
    }

    private fun themeSpatialSpec(isMotionRemoved: Boolean): Any {
        var spec: Any = Unit
        compose.setContent {
            DragonEyeTheme(isMotionRemoved) { spec = MaterialTheme.motionScheme.spatialSpec() }
        }
        return compose.runOnIdle { spec }
    }

    private fun MotionScheme.spatialSpec(): Any = defaultSpatialSpec<Float>()
}
