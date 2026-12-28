package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.BucketResult
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage

/** The [chart] of a model with buckets, or what is in its place without a model. */
@Composable
internal fun <T : Any> BucketPanel(
    result: BucketResult<T>?,
    modifier: Modifier = Modifier,
    chart: @Composable (T, Modifier) -> Unit,
) {
    val model = result?.model
    if (result == null) {
        CalculatingPanel(modifier)
    } else if (model == null) {
        PanelMessage(result.reason(), modifier)
    } else {
        chart(model, modifier)
    }
}
