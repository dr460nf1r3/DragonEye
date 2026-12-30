package org.dr460nf1r3.dragoneye.feature.notifications.rules

import org.dr460nf1r3.dragoneye.core.notify.SilenceRule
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
class SilenceSectionScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h400dp-notnight-xhdpi")
    fun light() = section("Silences")

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h400dp-night-xhdpi")
    fun dark() = section("Silences_dark")

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h400dp-notnight-xhdpi")
    fun german() = section("Silences_german")

    @Test
    @Config(qualifiers = "w400dp-h800dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = section("Silences_large_font")

    @Test
    @Config(qualifiers = "w400dp-h200dp-notnight-xhdpi")
    fun off() = section("Silences_off", SilenceRule(isOn = false))

    private fun section(
        name: String,
        rule: SilenceRule = SilenceRule(isForAll = true),
    ) = picture(name) { SilenceSection(rule = rule, onChange = {}) }
}
