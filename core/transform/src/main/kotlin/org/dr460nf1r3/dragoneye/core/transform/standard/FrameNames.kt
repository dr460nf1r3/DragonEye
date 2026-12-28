package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * The name of the frame or of its values.
 * Ported from packages/grafana-data/src/field/fieldState.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun displayNameOf(frame: Frame): String =
    frame.name.orEmpty().ifEmpty {
        frame.fields
            .filter { it.column !is Column.Times }
            .joinToString { sourceName(it, frame, listOf(frame)) }
            .ifEmpty { if (frame.refId.isEmpty()) "Series" else "Series (${frame.refId})" }
    }
