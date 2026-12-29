package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The number of the entries that have no space in a panel, with the [worst] of their states, so that a panel does not
 * look good while it hides a problem. The [errors] are the ones of the hidden entries. On an area with a colour, the
 * text and the mark have the [filledColor].
 */
@Composable
public fun MoreItems(
    count: Int,
    modifier: Modifier = Modifier,
    worst: Severity? = null,
    errors: Int = 0,
    filledColor: Color? = null,
) {
    if (count <= 0) return
    val more = pluralStringResource(R.plurals.chart_more, count = count, count)
    val failed = if (errors > 0) pluralStringResource(R.plurals.chart_errors, count = errors, errors) else null
    val text = listOfNotNull(more, failed).joinToString()
    val spoken = if (worst == null || failed != null) text else text.withState(worst)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        worst?.let { SeverityIcon(it, color = filledColor ?: Color.Unspecified) }
        LegendText(
            text = text,
            modifier = Modifier.semantics { contentDescription = spoken },
            color = filledColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
