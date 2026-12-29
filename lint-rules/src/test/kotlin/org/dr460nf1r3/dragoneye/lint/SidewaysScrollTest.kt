package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class SidewaysScrollTest {
    private val rule = SidewaysScroll(Config.empty)

    @Test
    fun `names the correction of content that scrolls to the side`() {
        rule.assertFinds(
            "import androidx.compose.foundation.horizontalScroll",
            "import androidx.compose.foundation.horizontalScroll as sideways",
            "import androidx.compose.foundation.lazy.LazyRow",
            "import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow",
            correction = "Use ChipRow, or a sheet with the choices below each other",
        )
    }

    @Test
    fun `accepts content that wraps or scrolls down`() {
        rule.assertAccepts(
            "import androidx.compose.foundation.lazy.LazyColumn",
            "import androidx.compose.foundation.verticalScroll",
            "import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow",
        )
    }
}
