package org.dr460nf1r3.dragoneye.feature.notifications.rules

import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatchSectionScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h180dp-notnight-xhdpi")
    fun light() = section("Watch")

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h180dp-night-xhdpi")
    fun dark() = section("Watch_dark")

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h180dp-notnight-xhdpi")
    fun german() = section("Watch_german")

    @Test
    @Config(qualifiers = "w400dp-h360dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = section("Watch_large_font")

    @Test
    @Config(qualifiers = "w400dp-h180dp-notnight-xhdpi")
    fun appLock() = section("Watch_app_lock", isAppLockEnabled = true)

    private fun section(
        name: String,
        isAppLockEnabled: Boolean = false,
    ) = picture(name) { WatchSection(isOn = true, isAppLockEnabled = isAppLockEnabled, onChange = {}) }
}
