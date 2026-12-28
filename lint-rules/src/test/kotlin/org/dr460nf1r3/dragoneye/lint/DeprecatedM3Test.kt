package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class DeprecatedM3Test {
    private val rule = DeprecatedM3(Config.empty)

    @Test
    fun `names the replacement of a segmented button`() {
        rule.assertFinds(
            "import androidx.compose.material3.SegmentedButton",
            "import androidx.compose.material3.SegmentedButton as Choice",
            "import androidx.compose.material3.SingleChoiceSegmentedButtonRow",
            "import androidx.compose.material3.MultiChoiceSegmentedButtonRow",
            correction = "Use ButtonGroup",
        )
    }

    @Test
    fun `names the replacement of a bottom app bar`() {
        rule.assertFinds(
            "import androidx.compose.material3.BottomAppBar",
            correction = "Use HorizontalFloatingToolbar",
        )
    }

    @Test
    fun `accepts the Expressive components`() {
        rule.assertAccepts(
            "import androidx.compose.material3.ButtonGroup",
            "import androidx.compose.material3.HorizontalFloatingToolbar",
            "import com.example.BottomAppBar",
        )
    }
}
