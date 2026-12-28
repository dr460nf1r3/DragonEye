package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A row has 40 dp. The last line has 16 dp for its text and 4 dp above it. */
@RunWith(RobolectricTestRunner::class)
class FittingRowsTest {
    @get:Rule
    val compose = createComposeRule()

    private var asked = 0

    @Test
    fun `all rows are visible if they fit exactly`() {
        show(height = 200.dp)

        assertEquals(listOf(0, 1, 2, 3, 4), visible())
        compose.onNodeWithText("more", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the number of the others needs space too`() {
        show(height = 139.dp)

        assertEquals(listOf(0, 1), visible())
        compose.onNodeWithText("3 more").assertIsDisplayed()
    }

    @Test
    fun `a row more fits if the space for the number is there`() {
        show(height = 140.dp)

        assertEquals(listOf(0, 1, 2), visible())
        compose.onNodeWithText("2 more").assertIsDisplayed()
    }

    @Test
    fun `the content can end earlier`() {
        show(height = 140.dp, lastOf = { it - 1 })

        assertEquals(listOf(0, 1), visible())
        compose.onNodeWithText("3 more").assertIsDisplayed()
    }

    @Test
    fun `of thousands of rows only the ones that can be visible are made`() {
        show(height = 100.dp, count = 5_000)

        compose.onNodeWithText("4998 more").assertIsDisplayed()
        assertEquals(3, asked)
    }

    private fun visible() =
        (0 until 5).filter { index ->
            val nodes = compose.onAllNodesWithText("Row $index").fetchSemanticsNodes()
            nodes.any { it.layoutInfo.isPlaced }
        }

    private fun show(
        height: Dp,
        count: Int = 5,
        lastOf: (Int) -> Int = { it },
    ) {
        compose.setContent {
            Themed {
                Box(Modifier.height(height)) {
                    FittingRows(count = count, more = { Text("${count - it} more") }, lastOf = lastOf) { index ->
                        asked = maxOf(a = asked, b = index + 1)
                        Text("Row $index", Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}
