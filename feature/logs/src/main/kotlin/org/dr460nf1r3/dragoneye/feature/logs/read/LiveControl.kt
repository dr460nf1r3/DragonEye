package org.dr460nf1r3.dragoneye.feature.logs.read

import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDrafts
import org.dr460nf1r3.dragoneye.feature.logs.editor.canBeLive
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch

/** What the user does with the live tail. The [onRun] runs a query, with or without a place in the history. */
internal class LiveControl(
    private val drafts: LogDrafts,
    private val reader: LogReader,
    private val onRun: (query: LogDraft, isRepeated: Boolean) -> Unit,
) {
    /** A period that is over has no new lines, so the last hour takes its place. */
    fun start() {
        val draft = drafts.current
        if (reader.isOver(draft.window)) drafts.write(draft.copy(window = LogSearch.LAST_HOUR))
        onRun(drafts.current, false)
    }

    /** Repeats the tail that ended with an error, also if the user already writes another query. */
    fun retry() {
        drafts.lastRun?.let { onRun(it, true) }
    }

    /** True if the tail that runs also has the new lines of this [query]. */
    fun continuesWith(query: LogDraft): Boolean =
        reader.live.value.isOn && query.canBeLive() && !reader.isOver(query.window)

    fun follow(isAtNewest: Boolean) {
        reader.follow(isAtNewest)
    }

    fun show(isVisible: Boolean) {
        reader.show(isVisible)
    }
}
