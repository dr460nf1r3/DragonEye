package org.dr460nf1r3.dragoneye.core.ui.theme

import android.app.UiModeManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ThemeContrastTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `reads the three steps of the system settings`() {
        val steps = listOf(-1f, 0f, 0.5f, 1f).map { ThemeContrast.fromSystem(it) }

        assertEquals(
            listOf(ThemeContrast.STANDARD, ThemeContrast.STANDARD, ThemeContrast.MEDIUM, ThemeContrast.HIGH),
            steps,
        )
    }

    @Test
    fun `the colours of the wallpaper tell their contrast`() {
        assertEquals(ThemeContrast.STANDARD, dynamicLightColorScheme(context).contrast)
        assertEquals(ThemeContrast.STANDARD, dynamicDarkColorScheme(context).contrast)
    }

    @Test
    fun `the colours of DragonEye follow the setting while the app is open`() {
        var shown = ThemeContrast.STANDARD
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true, colors = ThemeColors.BRAND) {
                shown = MaterialTheme.colorScheme.contrast
            }
        }
        assertEquals(ThemeContrast.STANDARD, compose.runOnIdle { shown })

        compose.runOnUiThread { setContrast(1f) }
        assertEquals(ThemeContrast.HIGH, compose.runOnIdle { shown })

        compose.runOnUiThread { setContrast(0.5f) }
        assertEquals(ThemeContrast.MEDIUM, compose.runOnIdle { shown })
    }

    private fun setContrast(value: Float) {
        shadowOf(context.getSystemService(UiModeManager::class.java)).setContrast(value)
    }
}
