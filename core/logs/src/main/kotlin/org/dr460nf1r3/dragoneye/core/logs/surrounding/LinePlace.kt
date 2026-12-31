package org.dr460nf1r3.dragoneye.core.logs.surrounding

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

private const val METADATA = 1
private const val TEXT = 2
private const val EXACT = TEXT + METADATA

/**
 * Where a line is in the logs. Android can store the arguments of a screen, so this has only checksums of the text and
 * of the structured metadata.
 */
@Serializable
public data class LinePlace(
    /** The UID of the data source. */
    val source: String,
    /** Of the stream. An older Loki also has the labels of a parser here. */
    val labels: Map<String, String>,
    @Serializable(InstantSerializer::class)
    val time: Instant,
    internal val text: Int,
    internal val metadata: Int,
) {
    /** For the title of a screen. */
    val stream: LogStream
        get() = LogStream(labels)

    public constructor(source: String, line: LogLine) : this(
        source = source,
        labels = line.stream.labels,
        time = line.time,
        text = line.text.hashCode(),
        metadata = line.metadata.hashCode(),
    )
}

internal fun LinePlace.isAt(line: LogLine): Boolean = likeness(line) == EXACT

/**
 * How well a [line] with the same time matches. The query of the user can have another text for the line, for example
 * after a `line_format`, and it can leave out metadata.
 */
internal fun LinePlace.likeness(line: LogLine): Int {
    val ofText = if (line.text.hashCode() == text) TEXT else 0
    val ofMetadata = if (line.metadata.hashCode() == metadata) METADATA else 0
    return ofText + ofMetadata
}
