package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.FactLines
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.layout.SheetColumn
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** All that a trace knows about a [span]. An address in it is text and not a link, because it comes from a server. */
@Composable
internal fun SpanSheet(
    scene: TraceScene,
    span: Span,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) {
        SheetColumn(gap = MaterialTheme.spacing.sectionGap) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
                Text(
                    text = span.operation,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.semantics { heading() },
                )
                FactLines(note = span.service, facts = StableList(factsOf(span, scene)))
            }
            AttributeSection(stringResource(R.string.diagram_attributes), StableList(span.attributes))
            if (span.events.isNotEmpty()) {
                Section(stringResource(R.string.diagram_events)) {
                    span.events.forEach { event ->
                        val time = stringResource(R.string.diagram_after_start, scene.sinceStart(event.time))
                        Text(
                            text = listOf(event.name, time).filter(String::isNotEmpty).joinToString(),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        FactLines(note = "", facts = event.attributes.facts())
                    }
                }
            }
            AttributeSection(stringResource(R.string.diagram_service), StableList(span.serviceAttributes))
            TextSection(stringResource(R.string.diagram_warnings), StableList(span.warnings))
            TextSection(stringResource(R.string.diagram_stack_traces), StableList(span.stackTraces))
        }
    }
}

@Composable
private fun factsOf(
    span: Span,
    scene: TraceScene,
): List<PlaneFact> =
    listOf(
        R.string.diagram_start to stringResource(R.string.diagram_after_start, scene.sinceStart(span.start)),
        R.string.diagram_duration to scene.durationOf(span.duration),
        R.string.diagram_status to span.statusName.orEmpty(),
        R.string.diagram_status_message to span.statusMessage,
        R.string.diagram_kind to span.kind,
        R.string.diagram_library to span.library,
        R.string.diagram_trace_state to span.state,
        R.string.diagram_span_id to span.id,
    ).filter { (_, value) -> value.isNotEmpty() }.map { (name, value) -> PlaneFact(stringResource(name), value) }

private fun TraceScene.sinceStart(time: Double) = durationOf((time - trace.start).coerceAtLeast(0.0))

private fun List<Attribute>.facts() = StableList(map { PlaneFact(name = it.name, value = it.value) })

@Composable
private fun AttributeSection(
    title: String,
    attributes: StableList<Attribute>,
) {
    if (attributes.isNotEmpty()) Section(title) { FactLines(note = "", facts = attributes.facts()) }
}

@Composable
private fun TextSection(
    title: String,
    texts: StableList<String>,
) {
    if (texts.isNotEmpty()) {
        Section(title) { texts.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) } }
    }
}
