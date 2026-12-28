package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

internal const val VALUE_NAME = "Value"
private const val NAME_LABEL = "name"

/**
 * The [key] and the [values] of one frame of a join.
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class JoinTable private constructor(
    val key: Field,
    val values: List<Field>,
) {
    companion object {
        /** Null if the [frame] has no key. */
        fun from(
            frame: Frame,
            isKey: FieldTest,
            isKept: FieldTest,
        ): JoinTable? {
            val place = frame.fields.indexOfFirst { isKey(it, frame) }
            return frame.fields.getOrNull(place)?.let { key ->
                val others = frame.fields.filterIndexed { index, field -> index != place && isKept(field, frame) }
                JoinTable(key = key, values = others.map { it.namedAfter(frame) })
            }
        }

        private fun Field.namedAfter(frame: Frame): Field {
            val frameName = frame.name.orEmpty()
            return when {
                frameName.isEmpty() -> this
                name == VALUE_NAME -> copy(name = frameName)
                NAME_LABEL in labels -> this
                else -> copy(labels = labels + (NAME_LABEL to frameName))
            }
        }
    }
}
