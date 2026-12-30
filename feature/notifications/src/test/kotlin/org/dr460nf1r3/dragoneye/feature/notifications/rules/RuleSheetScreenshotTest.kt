package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RuleSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun phone() = sheet("Rule")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = sheet("Rule_dark")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = sheet("Rule_wide")

    private fun sheet(name: String) =
        compose.windowPicture(name) {
            RuleSheet(
                severity = AlertSeverity.WARNING,
                rule = SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT),
                onChange = {},
                onClose = {},
            )
        }
}
