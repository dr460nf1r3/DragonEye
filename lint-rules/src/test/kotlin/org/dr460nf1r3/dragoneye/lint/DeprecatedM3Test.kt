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
    fun `names the replacement of a dropdown menu`() {
        rule.assertFinds(
            "import androidx.compose.material3.DropdownMenu",
            "import androidx.compose.material3.DropdownMenu as Menu",
            "import androidx.compose.material3.ExposedDropdownMenuBox",
            correction = "Use MenuButton, OverflowMenu or MenuAnchor of core:ui",
        )
    }

    @Test
    fun `accepts the components of the watch`() {
        rule.assertAccepts(
            "import androidx.wear.compose.material3.DropdownMenu",
            "import androidx.wear.compose.material3.SegmentedButton",
        )
    }

    @Test
    fun `accepts the Expressive components`() {
        rule.assertAccepts(
            "import androidx.compose.material3.ButtonGroup",
            "import androidx.compose.material3.DropdownMenuItem",
            "import androidx.compose.material3.HorizontalFloatingToolbar",
            "import com.example.BottomAppBar",
        )
    }
}
