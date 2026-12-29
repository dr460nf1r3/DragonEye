package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class UnsharedComponentTest {
    private val rule = UnsharedComponent(Config.empty)

    @Test
    fun `names the shared menu`() {
        rule.assertFinds(
            "import androidx.compose.material3.CheckableDropdownMenuItem",
            "import androidx.compose.material3.DropdownMenuGroup",
            "import androidx.compose.material3.DropdownMenuItem",
            "import androidx.compose.material3.DropdownMenuPopup",
            "import androidx.compose.material3.DropdownMenuPopup as Popup",
            "import androidx.compose.material3.SelectableDropdownMenuItem",
            correction = "Use MenuButton, OverflowMenu or MenuAnchor of core:ui",
        )
    }

    @Test
    fun `names the shared sheet`() {
        rule.assertFinds(
            "import androidx.compose.material3.ModalBottomSheet",
            correction = "Use ChoiceSheet of core:ui",
        )
    }

    @Test
    fun `names the shared row of a list`() {
        rule.assertFinds(
            "import androidx.compose.material3.ListItem",
            "import androidx.compose.material3.SegmentedListItem",
            correction = "Use ListRow, RadioRow, CheckRow or SwitchRow of core:ui",
        )
    }

    @Test
    fun `names the shared top bar`() {
        rule.assertFinds(
            "import androidx.compose.material3.CenterAlignedTopAppBar",
            "import androidx.compose.material3.LargeFlexibleTopAppBar",
            "import androidx.compose.material3.LargeTopAppBar",
            "import androidx.compose.material3.MediumFlexibleTopAppBar",
            "import androidx.compose.material3.MediumTopAppBar",
            "import androidx.compose.material3.TopAppBar",
            "import androidx.compose.material3.TwoRowsTopAppBar",
            correction = "Use ScreenTopBar of core:ui",
        )
    }

    @Test
    fun `accepts the shared components and the types that they take`() {
        rule.assertAccepts(
            "import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar",
            "import androidx.compose.material3.ListItemDefaults",
            "import androidx.compose.material3.TopAppBarDefaults",
        )
    }

    @Test
    fun `accepts the components of the watch`() {
        rule.assertAccepts("import androidx.wear.compose.material3.ListItem")
    }
}
