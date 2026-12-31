package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.hasText
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The overview of `feature:settings` with the section of `feature:assistant`. Only the app has both. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsOverviewScreenshotTest : LocalGrafanaRules() {
    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `the assistant is off and its entry opens the setup`() {
        app.save(grafana.profile("Home"))
        app.show(SettingsKey)
        app.waitFor(hasText("Assistant for Home"), "the settings have no assistant")
        compose.windowPicture("Settings_assistant")

        compose.press("Assistant for Home")

        app.waitFor(hasText("Connect a model"), "the entry does not open the setup")
    }
}
