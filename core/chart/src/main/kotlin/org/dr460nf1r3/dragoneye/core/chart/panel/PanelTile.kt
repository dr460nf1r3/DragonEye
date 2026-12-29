package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Tile
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Says that the app has no drawing for a type of panel, and why. The [content] is below, for example a button. */
@Composable
public fun PanelTile(
    tile: Tile,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap),
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Text(
                text = stringResource(R.string.chart_unsupported, tile.typeName),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(tile.explanation),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        content()
    }
}

@get:StringRes
private val Tile.explanation: Int
    get() =
        when ((this as? Unsupported)?.reason) {
            Reason.EXTERNAL_PLUGIN -> R.string.chart_unsupported_plugin
            Reason.BROWSER_ONLY -> R.string.chart_unsupported_browser
            Reason.NO_LIBRARY_PANEL -> R.string.chart_unsupported_library
            Reason.OLD_OPTIONS -> R.string.chart_unsupported_old
            Reason.UNKNOWN_CALCULATION -> R.string.chart_unsupported_calculation
            Reason.LOG_SOURCE -> R.string.chart_unsupported_log_source
            Reason.NO_LOKI -> R.string.chart_no_loki
            null -> R.string.chart_unsupported_version
        }
