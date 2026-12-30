package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileForTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UnsharedComponentTest {
    @get:Rule
    val folder = TemporaryFolder()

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
    fun `names the shared buttons`() {
        rule.assertFinds(
            "import androidx.compose.material3.Button",
            "import androidx.compose.material3.FilledTonalButton",
            "import androidx.compose.material3.OutlinedButton",
            correction = "Use MainButton, FirstButton, SecondButton, OtherButton or NoticeButton of core:ui",
        )
    }

    @Test
    fun `names the shared dialog`() {
        rule.assertFinds(
            "import androidx.compose.material3.AlertDialog",
            "import androidx.compose.material3.BasicAlertDialog",
            correction = "Use QuestionDialog or DeletionDialog of core:ui",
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
    fun `names the shared scroll of a top bar`() {
        rule.assertFinds(
            "import androidx.compose.material3.TopAppBarDefaults",
            correction = "Use rememberBarScroll or rememberHidingBarScroll of core:ui",
        )
    }

    @Test
    fun `names the shared text field`() {
        rule.assertFinds(
            "import androidx.compose.foundation.text.BasicSecureTextField",
            "import androidx.compose.foundation.text.BasicTextField",
            "import androidx.compose.material3.OutlinedSecureTextField",
            "import androidx.compose.material3.OutlinedTextField",
            "import androidx.compose.material3.SecureTextField",
            "import androidx.compose.material3.TextField",
            correction = "Use InputField, SecretInputField or SearchField of core:ui",
        )
    }

    @Test
    fun `asks for a shared component if there is none yet`() {
        rule.assertFinds(
            "import androidx.compose.material3.ComponentOfTheNextRelease",
            "import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel",
            "import androidx.compose.ui.window.Dialog",
            correction = "Add a component to core:ui",
        )
    }

    @Test
    fun `accepts the shared components and the types that they take`() {
        rule.assertAccepts(
            "import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar",
            "import androidx.compose.material3.ListItemDefaults",
            "import androidx.compose.material3.LocalContentColor",
            "import androidx.compose.material3.TopAppBarScrollBehavior",
            "import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy",
            "import androidx.compose.material3.rememberDatePickerState",
        )
    }

    @Test
    fun `accepts the parts that a component is made of`() {
        rule.assertAccepts(
            "import androidx.compose.material3.Icon",
            "import androidx.compose.material3.MaterialTheme",
            "import androidx.compose.material3.Scaffold",
            "import androidx.compose.material3.Surface",
            "import androidx.compose.material3.Text",
        )
    }

    @Test
    fun `accepts the components of the watch`() {
        rule.assertAccepts("import androidx.wear.compose.material3.ListItem")
    }

    @Test
    fun `accepts an exception only for its component in its file`() {
        val names = listOf("Button", "Card", "SplitButtonLayout")
        assertEquals(listOf("Card"), names.foundIn("feature/alerts/src/main/kotlin/org/AlertHero.kt"))
        assertEquals(names, names.foundIn("feature/silences/src/main/kotlin/org/AlertHero.kt"))
        assertEquals(names, names.foundIn("feature/alerts/src/main/kotlin/org/SmallAlertHero.kt"))
    }

    private fun List<String>.foundIn(path: String): List<String> {
        val exceptions = listOf("feature/alerts/AlertHero.kt: Button, SplitButtonLayout")
        val file = folder.root.resolve(path)
        file.parentFile.mkdirs()
        file.writeText(joinToString("\n") { "import androidx.compose.material3.$it" })
        return UnsharedComponent(TestConfig("exceptions" to exceptions))
            .lint(compileForTest(file.toPath()))
            .map { it.message.substringAfter("use of ").substringBefore(".") }
    }
}
