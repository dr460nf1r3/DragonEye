package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class Concatenate(
    val frameNameMode: NameMode = NameMode.FIELD_NAME,
    val frameNameLabel: String = "frame",
) {
    /** Where the name of the frame goes. */
    internal enum class NameMode {
        @SerialName("drop")
        DROP,

        @SerialName("field")
        FIELD_NAME,

        @SerialName("label")
        LABEL,
    }
}

/**
 * Puts all fields next to each other. A short column gets missing values at its end.
 * Ported from packages/grafana-data/src/transformations/transformers/concat.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val CONCATENATE =
    stepWith<Concatenate> { frames, _ -> if (frames.size < 2) frames else listOf(concatenated(frames)) }

private fun Concatenate.concatenated(frames: List<Frame>): Frame {
    val size = frames.maxOf(Frame::rows)
    checkSize(rows = size.toLong(), columns = frames.sumOf { it.fields.size })
    val rows = IntArray(size) { it }
    val fields =
        frames.flatMap { frame ->
            frame.fields.map { field ->
                val named = field.namedAfter(frame.name.orEmpty(), this)
                if (named.column.size == size) named else named.copy(column = named.column.rowsAt(rows))
            }
        }
    return Frame(refId = "", name = null, fields = fields)
}

private fun Field.namedAfter(
    frameName: String,
    options: Concatenate,
): Field =
    when {
        frameName.isEmpty() || options.frameNameMode == Concatenate.NameMode.DROP -> {
            this
        }

        options.frameNameMode == Concatenate.NameMode.LABEL -> {
            copy(
                labels = labels + (options.frameNameLabel to frameName),
            )
        }

        name.isEmpty() || name == VALUE_NAME -> {
            copy(name = frameName)
        }

        else -> {
            copy(name = "$frameName · $name")
        }
    }
