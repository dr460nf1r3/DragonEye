package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R

/** Says that the app has no drawing for a type of panel. */
@Composable
internal fun PanelTile(
    typeName: String,
    modifier: Modifier = Modifier,
) {
    PanelMessage(stringResource(R.string.chart_unsupported, typeName), modifier)
}
