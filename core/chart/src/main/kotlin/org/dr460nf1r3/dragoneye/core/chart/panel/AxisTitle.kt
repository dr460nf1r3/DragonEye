package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.data.AxisName

/** The name of the horizontal axis below its labels. The end of a name from the dashboard can be cut off. */
@Composable
internal fun AxisTitle(
    name: AxisName,
    modifier: Modifier = Modifier,
) {
    val width = rememberPlotText().widthOf(name.text)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (!name.isOwn || width <= constraints.maxWidth) {
            Text(
                text = name.text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
