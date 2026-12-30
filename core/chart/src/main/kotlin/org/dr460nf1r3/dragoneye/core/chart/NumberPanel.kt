package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.MissingNumber
import org.dr460nf1r3.dragoneye.core.chart.panel.Numbers
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelBoundary
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

/**
 * The value of a stat panel in a low card of a list, which has the padding `cardPadding`. The value always has the same
 * size and starts at the same place, and the [card] gets the colours of a value that needs attention. [PanelChart] is
 * for each other place.
 */
@Composable
public fun NumberPanel(
    panel: Panel,
    data: PanelData,
    card: NumberCardState,
    modifier: Modifier = Modifier,
    range: TimeRange? = null,
    zone: ZoneId = deviceZone(),
) {
    val content = panel.content as? PanelContent.Stat ?: return
    val refused = remember(SameObject(data)) { RefusedExpressions(data.refusedRegexes) }
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap), modifier = modifier) {
        PanelBoundary(panel, SameObject(data), range, modifier = Modifier.weight(1f).fillMaxHeight()) {
            val input = rememberInput(panel = panel, data = data, refused = refused, range = range, zone = zone)
            if (input == null) {
                CalculatingPanel()
            } else {
                Values(
                    shown = ShownInput(input, touch = null, spokenText(panel, input, StableList(emptyList()))),
                    reduce = content.reduce,
                    modifier = Modifier.fillMaxSize(),
                    empty = { inner -> MissingNumber(stringResource(R.string.chart_no_data), inner) },
                ) { values, inner ->
                    Numbers(values = values, content = content, window = input.window, card = card, modifier = inner)
                }
            }
        }
        NoticeMark(data, refused)
    }
}
