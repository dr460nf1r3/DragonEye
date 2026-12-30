package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class MenuScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions =
        Menu(
            listOf(
                Menu.Entry("Show logs", onClick = {}, icon = R.drawable.ui_log),
                Menu.Entry("Open query", onClick = {}, icon = R.drawable.ui_query),
            ),
            listOf(
                Menu.Entry(
                    label = "Settings",
                    onClick = {},
                    mark = Menu.Mark(Severity.WARNING, "Something is missing"),
                    icon = R.drawable.ui_settings,
                ),
            ),
        )

    private val names =
        listOf(
            Menu.Entry(label = "Homelab", onClick = {}, isChosen = true, detail = "Signed in as Kim"),
            Menu.Entry("Work", onClick = {}, isChosen = false),
            Menu
                .Entry(
                    label = "Club",
                    onClick = {},
                    isChosen = false,
                    detail = "The phone cannot read the login. ".repeat(9),
                ),
        )

    @Test
    fun groups() = open("Menu_groups", actions)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun groupsDark() = open("Menu_groups_dark", actions)

    @Test
    @Config(fontScale = 2f)
    fun groupsLargeFont() = open("Menu_groups_large_font", actions)

    @Test
    fun choice() = open("Menu_choice", choices(isMulti = false, chosen = setOf("30s")))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun severalChoicesDark() = open("Menu_several_choices_dark", choices(isMulti = true, chosen = setOf("Off", "30s")))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun secondLinesDark() = open("Menu_second_lines_dark", Menu(names))

    @Test
    @Config(fontScale = 2f)
    fun secondLinesLargeFont() = open("Menu_second_lines_large_font", Menu(names))

    // A touch would leave a ripple with random sparks in the image.
    private fun open(
        name: String,
        menu: Menu,
    ) {
        compose.setContent { Themed(Modifier.fillMaxSize()) { Box { OverflowMenu(menu) } } }
        compose.onNodeWithContentDescription("More").performSemanticsAction(SemanticsActions.OnClick)
        compose.windowPicture(name)
    }

    private fun choices(
        isMulti: Boolean,
        chosen: Set<String>,
    ): Menu {
        val entries = listOf("Off", "10s", "30s", "1m").map { Menu.Entry(it, onClick = {}, isChosen = it in chosen) }
        return Menu(listOf(entries), isMulti)
    }
}
