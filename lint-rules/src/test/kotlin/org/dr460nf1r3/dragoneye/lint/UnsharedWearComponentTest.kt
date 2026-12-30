package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class UnsharedWearComponentTest {
    private val rule = UnsharedWearComponent(Config.empty)

    @Test
    fun `names the package with the shared components`() {
        rule.assertFinds(
            "import androidx.wear.compose.material3.MaterialTheme",
            "import androidx.wear.compose.material3.ScreenScaffold",
            "import androidx.wear.compose.material3.Text as WatchText",
            "import androidx.wear.compose.material3.lazy.rememberTransformationSpec",
            correction = "Use a composable of wear.app.look",
        )
    }

    @Test
    fun `finds an import without a name and a component that this version of Material does not have`() {
        rule.assertFinds(
            "import androidx.wear.compose.material3.*",
            "import androidx.wear.compose.material3.ComponentOfTheNextYear",
            correction = "Use a composable of wear.app.look",
        )
    }

    @Test
    fun `accepts the shared components and the other libraries`() {
        rule.assertAccepts(
            "import org.dr460nf1r3.dragoneye.wear.app.look.WatchList",
            "import androidx.wear.compose.foundation.LocalAmbientModeManager",
            "import androidx.wear.compose.material3adaptive.Pane",
            "import androidx.wear.protolayout.material3.text",
            "import androidx.compose.material3.Text",
        )
    }
}
