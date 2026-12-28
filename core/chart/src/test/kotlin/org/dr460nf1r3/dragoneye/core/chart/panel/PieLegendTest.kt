package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.pieOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PieLegendTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `one line has the largest slice and the number of the others`() {
        val fields = fieldsOf(*Array(5) { seriesOf("slice-$it", listOf(5.0 - it)) })
        val items = StableList(pieOf(fields, PieChartContent(reduceWith())).items)
        compose.setContent {
            PieLegend(items, StableList(listOf(Part.VALUE)), Modifier.width(300.dp).height(20.dp))
        }

        compose.onNodeWithText("slice-0").assertIsDisplayed()
        val bounds = compose.onNodeWithText("+4 more").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("$bounds", bounds.bottom <= 20.dp && bounds.right <= 300.dp)
    }
}
