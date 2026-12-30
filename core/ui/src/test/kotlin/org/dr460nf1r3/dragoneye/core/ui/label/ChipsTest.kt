package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChipsTest {
    @get:Rule
    val compose = createComposeRule()

    private var isChosen by mutableStateOf(false)

    @Test
    fun `a filter tells its state after each tap`() {
        show {
            ChoiceChip(
                text = "Down 1",
                isChosen = isChosen,
                onClick = { isChosen = !isChosen },
                mark = Severity.CRITICAL,
            )
        }

        compose.onNodeWithText("Down 1").assertIsNotSelected().performClick()
        compose.onNodeWithText("Down 1").assertIsSelected()
    }

    @Test
    fun `the chip of a menu is chosen as long as one of its entries is`() {
        show {
            val entry = Menu.Entry("node", onClick = { isChosen = !isChosen }, isChosen = isChosen)
            MenuChip("Pools", Menu(listOf(listOf(entry)), isMulti = true))
        }

        compose.onNodeWithText("Pools").assertIsNotSelected().performClick()
        compose.onNodeWithText("node").performClick()

        compose.onNodeWithText("Pools").assertIsSelected()
    }

    @Test
    fun `all chips and pills in a row have one height`() {
        show {
            ChoiceChip("choice", isChosen = true, onClick = {})
            MenuChip("menu", Menu())
            ActionChip("action", onClick = {}, icon = R.drawable.ui_add)
            RemovableChip(PillText("filter"), description = "Remove", onRemove = {})
            Pill(PillText("tag"), onClick = {})
        }

        listOf("choice", "menu", "action", "filter", "tag").forEach { text ->
            compose.onNodeWithText(text).assertHeightIsEqualTo(32.dp)
        }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { VisibleSizes { Column { content() } } }
        }
    }
}
