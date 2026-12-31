package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent

/** Puts one streamed answer together. */
internal interface AnswerReader {
    /** Null if the [event] has nothing for the app. After a `Finished` or a `Failed`, no other call follows. */
    fun read(event: JsonObject): ModelEvent?

    /** What the end of the stream means, or null if something is missing. */
    fun atEnd(): ModelEvent?
}
