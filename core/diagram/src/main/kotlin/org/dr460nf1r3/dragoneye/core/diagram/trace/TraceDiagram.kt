package org.dr460nf1r3.dragoneye.core.diagram.trace

import android.content.res.Resources
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.noData
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText

private val NEEDED = listOf(ID_FIELD, START_FIELD)

/** Only the first frame is a trace, as in Grafana. */
internal fun traceDiagram(request: DiagramRequest): Diagram {
    val words = request.words
    val frame =
        request.input.data.frames
            .firstOrNull()
    val missing = frame?.run { NEEDED.find { name -> fields.none { it.name == name } } }
    val trace = frame?.let(::spansOf)?.let(::traceOf)
    return when {
        missing != null -> {
            Diagram.Message(words.getString(R.string.diagram_missing_field, frame.name ?: frame.refId, missing))
        }

        trace == null -> {
            noData(words)
        }

        else -> {
            val scene = TraceScene(trace, TimeText(resources = words, zone = request.input.zone, is24Hour = true))
            Diagram.Spans(scene, scene.description(words))
        }
    }
}

private fun TraceScene.description(words: Resources): String {
    val spans = trace.rows.size
    val errors = trace.rows.count { it.span.isError }
    val parts =
        listOfNotNull(
            words.getQuantityString(R.plurals.diagram_spans, spans, spans),
            durationOf(trace.duration),
            if (errors > 0) words.getQuantityString(R.plurals.diagram_errors, errors, errors) else null,
        )
    return words.getString(R.string.diagram_trace, trace.root.title, parts.joinToString())
}
