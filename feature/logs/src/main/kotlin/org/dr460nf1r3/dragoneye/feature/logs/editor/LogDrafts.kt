package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.queryview.SavedDraft

/** The query in the editor, with the changes that do not run it. */
internal class LogDrafts(
    saved: SavedStateHandle,
    first: LogDraft,
) {
    private val kept = SavedDraft(saved, LogDraft.serializer(), first)
    val query: StateFlow<LogDraft> = kept.query
    val current: LogDraft get() = query.value
    var lastRun: LogDraft? by kept::lastRun

    /** False while the draft is the first one, which nothing changed. */
    val isKept: Boolean get() = kept.isKept

    /** The text for the field of the code mode. */
    val expression: String get() = current.expression

    fun write(draft: LogDraft) {
        kept.write(draft)
    }

    fun type(text: String) {
        if (text != expression) write(current.typed(text))
    }

    fun build(query: BuilderQuery) {
        write(current.built(query))
    }

    fun switchTo(mode: LogDraft.Mode) {
        write(current.switchedTo(mode))
    }
}
