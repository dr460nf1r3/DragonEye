package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.util.IdentityHashMap

internal typealias FieldNaming = (Field, Frame) -> String

/** The names that the fields have now, which they keep while a step removes and moves their neighbours. */
internal fun sourceNamesOf(frames: List<Frame>): FieldNaming {
    val names = IdentityHashMap<Field, String>()
    frames.forEach { frame -> frame.fields.forEach { if (it !in names) names[it] = sourceName(it, frame, frames) } }
    return { field, frame -> names[field] ?: sourceName(field, frame, frames) }
}

/** The names without the name of the frame. */
internal val NAMES_IN_FRAME: FieldNaming = { field, frame -> sourceName(field, frame, listOf(frame)) }
