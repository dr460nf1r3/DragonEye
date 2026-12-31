package org.dr460nf1r3.dragoneye.data.assistant

import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent

/** What the user can read of an answer. Two parts are two paragraphs, because a model can think between them. */
internal class AnswerText {
    private val text = StringBuilder()
    private var lastPart = 0

    fun add(
        part: Int,
        added: String,
    ): ModelEvent.TextAdded? {
        if (added.isEmpty()) return null
        val gap = if (text.isNotEmpty() && part != lastPart) "\n\n" else ""
        lastPart = part
        text.append(gap).append(added)
        return ModelEvent.TextAdded(gap + added)
    }

    override fun toString(): String = text.toString()
}
