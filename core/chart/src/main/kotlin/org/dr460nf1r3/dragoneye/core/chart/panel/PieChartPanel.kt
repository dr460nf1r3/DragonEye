package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.MAX_SLICES
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.isBelowZero
import org.dr460nf1r3.dragoneye.core.chart.data.texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LEGEND_SHARE = 0.4f
private const val LIST_SHARE = 0.5f

/** The pie in a dashboard, which does not react to a touch. */
@Composable
internal fun PieChartPanel(
    items: StableList<PieItem>,
    missing: Int,
    content: PieChartContent,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = items.isEmpty(), modifier = modifier) {
        Notices(items, missing)
        val rows = remember(items, content) { StableList(items.inLegend(content)) }
        val parts = remember(content) { StableList((content.legend.parts + content.labels - Part.NAME).toList()) }
        PieAndLegend(
            legendShare = LEGEND_SHARE,
            pie = { PiePlot(items, content) },
            legend =
                if (content.legend.isVisible) {
                    { PieLegend(rows, parts) }
                } else {
                    null
                },
            modifier = Modifier.weight(1f),
        )
    }
}

/** The pie of a whole screen. The user selects a slice in the pie or in the list. */
@Composable
internal fun LargePieChart(
    items: StableList<PieItem>,
    missing: Int,
    content: PieChartContent,
    description: String,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = items.isEmpty(), modifier = modifier) {
        val haptics = LocalHapticFeedback.current
        var key by rememberSaveable { mutableStateOf<String?>(null) }
        val selected = items.find { it.key == key }
        val onSelect: (PieItem?) -> Unit = { item ->
            if (item != null && item.key != key) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            key = item?.key
        }
        Notices(items, missing)
        PieAndLegend(
            legendShare = LIST_SHARE,
            pie = {
                PiePlot(
                    items = items,
                    content = content,
                    modifier = Modifier.semantics { contentDescription = description },
                    selected = selected,
                    onSelect = onSelect,
                )
            },
            legend = {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
                    ReadOut(
                        text = selected?.sentence() ?: stringResource(R.string.chart_no_place),
                        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.iconGap),
                    )
                    SliceList(items, selected, onSelect)
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
@ReadOnlyComposable
internal fun PieItem.sentence(): String {
    val (value, percent) = texts(setOf(Part.VALUE, Part.PERCENT))
    return stringResource(R.string.chart_slice, this.value.name, value, percent).withState(this.value.color)
}

/** The names of the values without a slice, because a negative share has no meaning. */
@Composable
internal fun StableList<PieItem>.belowZero(): String? =
    filter { it.isBelowZero }
        .joinToString { it.value.name }
        .takeIf { it.isNotEmpty() }
        ?.let { stringResource(R.string.chart_below_zero, it) }

@Composable
@ReadOnlyComposable
internal fun missingValues(count: Int): String? =
    if (count > 0) pluralStringResource(R.plurals.chart_missing_slices, count = count, MAX_SLICES, count) else null

@Composable
private fun Notices(
    items: StableList<PieItem>,
    missing: Int,
) {
    listOfNotNull(items.belowZero(), missingValues(missing)).forEach { PanelNotice(it, Severity.INFO) }
}

internal fun List<PieItem>.inLegend(content: PieChartContent): List<PieItem> =
    filter { it.value.field.isInLegend() }.take(content.legend.limit?.takeIf { it > 0 } ?: Int.MAX_VALUE)
