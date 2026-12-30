package org.dr460nf1r3.dragoneye.feature.notifications.matcher

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MatcherSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun phone() = sheet("Matchers")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = sheet("Matchers_dark")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = sheet("Matchers_german")

    private fun sheet(name: String) =
        compose.windowPicture(name) {
            MatcherSheet(
                matchers = Matchers(listOf(LabelMatcher(name = "team", value = "db"))),
                onSave = {},
                onClose = {},
            )
        }
}
