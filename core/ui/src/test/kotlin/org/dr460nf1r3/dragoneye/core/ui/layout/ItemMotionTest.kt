package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val FRAMES = 120
private val ITEM_SIZE = 100.dp

/** The spring of the expressive scheme goes a little past its end, and the default one of Compose does not. */
@RunWith(RobolectricTestRunner::class)
class ItemMotionTest {
    @get:Rule
    val compose = createComposeRule()

    private var names by mutableStateOf(listOf("a", "b", "c", "d"))

    @Test
    fun `an item of a list moves with the spring of the theme`() {
        assertExpressive {
            LazyColumn { items(names, key = { it }) { Item(it, Modifier.itemMotion(this)) } }
        }
    }

    @Test
    fun `an item of a grid moves with the spring of the theme`() {
        assertExpressive {
            LazyVerticalGrid(GridCells.Fixed(1)) { items(names, key = { it }) { Item(it, Modifier.itemMotion(this)) } }
        }
    }

    @Test
    fun `an item of a staggered grid moves with the spring of the theme`() {
        assertExpressive {
            LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1)) {
                items(names, key = { it }) { Item(it, Modifier.itemMotion(this)) }
            }
        }
    }

    private fun assertExpressive(list: @Composable () -> Unit) {
        compose.setContent { DragonEyeTheme(isMotionRemoved = false, content = list) }
        compose.mainClock.autoAdvance = false
        names = listOf("d", "a", "b", "c")

        val places =
            List(FRAMES) {
                compose.mainClock.advanceTimeByFrame()
                compose.onNodeWithText("a").getUnclippedBoundsInRoot().top
            }

        assertTrue("$places", places.any { it > ITEM_SIZE })
        assertTrue("$places", places.last() - ITEM_SIZE < 1.dp)
    }
}

@Composable
private fun Item(
    name: String,
    modifier: Modifier = Modifier,
) {
    Text(name, modifier.size(ITEM_SIZE))
}
