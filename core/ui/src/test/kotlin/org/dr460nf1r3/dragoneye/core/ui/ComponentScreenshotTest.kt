package org.dr460nf1r3.dragoneye.core.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityMarks
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.ThemeColors
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val NIGHT = "+night"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentScreenshotTest {
    @Test
    fun `severities in light`() = capture("Severities_light") { SeverityMarks() }

    @Test
    @Config(qualifiers = NIGHT)
    fun `severities in dark`() = capture("Severities_dark") { SeverityMarks() }

    @Test
    fun `severities in light with the brand colours`() =
        capture("Severities_brand_light", ThemeColors.BRAND) { SeverityMarks() }

    @Test
    @Config(qualifiers = NIGHT)
    fun `severities in dark with the brand colours`() =
        capture("Severities_brand_dark", ThemeColors.BRAND) { SeverityMarks() }

    @Test
    fun `error in light`() = capture("Error_light") { BlockedNetwork() }

    @Test
    @Config(qualifiers = NIGHT)
    fun `error in dark`() = capture("Error_dark") { BlockedNetwork() }

    private fun capture(
        name: String,
        colors: ThemeColors = ThemeColors.WALLPAPER,
        content: @Composable () -> Unit,
    ) = captureRoboImage("src/test/screenshots/$name.png") {
        DragonEyeTheme(isMotionRemoved = false, colors = colors) { Surface { content() } }
    }
}

@Composable
private fun BlockedNetwork() {
    ErrorState(error = StackError.LocalNetworkBlocked, onRetry = {}, onSignIn = {})
}
