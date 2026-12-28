package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription.Course
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription.Series
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

// Nobody listens to a hundred series.
private const val MAX_SERIES = 10

/** The sentences that a screen reader says instead of the marks. */
@Composable
@ReadOnlyComposable
internal fun descriptionText(description: ChartDescription): String {
    val series = description.series.take(MAX_SERIES).map { it.sentence() }
    val rest = description.series.size - series.size
    val end = if (rest > 0) listOf(pluralStringResource(R.plurals.chart_more, count = rest, rest)) else emptyList()
    val body = series.ifEmpty { listOf(stringResource(R.string.chart_no_data)) } + end
    return (listOf(description.title).filter { it.isNotEmpty() } + body + events(description)).joinToString(". ")
}

@Composable
@ReadOnlyComposable
private fun events(description: ChartDescription): List<String> =
    listOfNotNull(
        description.annotations.takeIf { it > 0 }?.let {
            pluralStringResource(R.plurals.chart_annotations, count = it, it)
        },
        description.firing
            .takeIf { it.isNotEmpty() }
            ?.let { stringResource(R.string.chart_firing_alerts, it.joinToString()) },
    )

@Composable
@ReadOnlyComposable
private fun Series.sentence(): String {
    val shown = last.orNoData()
    val values =
        when {
            course != null -> course.sentence(name, shown)
            lowest == null || highest == null -> stringResource(R.string.chart_series_value, name, shown)
            else -> stringResource(R.string.chart_series_range, name, shown, lowest, highest)
        }
    return if (severity == null) values else values.withState(severity)
}

/** The text of a value with the meaning of its [color], which a screen reader does not see. */
@Composable
@ReadOnlyComposable
internal fun String.withState(color: ChartColor?): String = color?.severity?.let { withState(it) } ?: this

@Composable
@ReadOnlyComposable
internal fun String.withState(severity: Severity) = stringResource(R.string.chart_with_state, this, severity.text())

@Composable
@ReadOnlyComposable
private fun Course.sentence(
    name: String,
    state: String,
): String {
    if (since == null) return stringResource(R.string.chart_state_constant, name, state)
    val changes = earlier.map { stringResource(R.string.chart_state_from, it.text.orNoData(), it.from) }
    val rest = if (more > 0) pluralStringResource(R.plurals.chart_state_more, count = more, more) else null
    return stringResource(R.string.chart_state_since, name, state, since) + ". " +
        stringResource(R.string.chart_state_before, (changes + listOfNotNull(rest)).joinToString(", "))
}

@Composable
@ReadOnlyComposable
private fun String.orNoData(): String = ifEmpty { stringResource(R.string.chart_no_data) }

@Composable
@ReadOnlyComposable
private fun Severity.text(): String =
    stringResource(
        when (this) {
            Severity.OK -> R.string.chart_ok
            Severity.INFO -> R.string.chart_state_info
            Severity.WARNING -> R.string.chart_state_warning
            Severity.CRITICAL -> R.string.chart_state_critical
            Severity.NEUTRAL -> R.string.chart_state_neutral
        },
    )

/** The marks have no meaning for a screen reader, so the [text] stands for all of them. */
internal fun Modifier.describedAs(text: String): Modifier = clearAndSetSemantics { contentDescription = text }
