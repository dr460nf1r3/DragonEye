package org.dr460nf1r3.dragoneye.data.assistant

import okio.BufferedSource
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

/** The answer of a stream. Nothing after its last event is read, because a server can keep the connection open. */
internal fun BufferedSource.modelEvents(reader: AnswerReader): Sequence<ModelEvent> =
    sequence {
        val received = serverEvents().iterator()
        var isStarted = false
        var last: ModelEvent? = null
        while (last == null && received.hasNext()) {
            val event = reader.eventOf(received.next())
            isStarted = true
            if (event is ModelEvent.TextAdded) yield(event) else last = event
        }
        val broken = if (isStarted) ModelFailure.Interrupted else ModelFailure.Unreadable
        yield(last ?: reader.orUnreadable { atEnd() } ?: ModelEvent.Failed(broken))
    }

private fun AnswerReader.eventOf(data: String): ModelEvent? =
    orUnreadable { read(requireNotNull(data.toJsonObject()) { "No JSON object" }) }

private fun AnswerReader.orUnreadable(read: AnswerReader.() -> ModelEvent?): ModelEvent? =
    try {
        read()
    } catch (_: IllegalArgumentException) {
        ModelEvent.Failed(ModelFailure.Unreadable)
    }
