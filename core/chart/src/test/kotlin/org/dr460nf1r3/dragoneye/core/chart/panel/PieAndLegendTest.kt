package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w700dp-h400dp")
class PieAndLegendTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the legend at the side is before the pie if the text goes to the left`() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PieAndLegend(
                    legendShare = 0.5f,
                    pie = { Box(Modifier.testTag("pie").fillMaxSize()) },
                    legend = { Box(Modifier.testTag("legend").size(20.dp)) },
                    modifier = Modifier.size(width = 600.dp, height = 200.dp),
                )
            }
        }

        val (pie, legend) = listOf("pie", "legend").map { compose.onNodeWithTag(it).getUnclippedBoundsInRoot() }
        assertTrue("$legend, $pie", legend.right <= pie.left)
    }
}
