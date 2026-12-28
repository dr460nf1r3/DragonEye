package org.dr460nf1r3.dragoneye.wear.app.look

import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.tile.StateWords

/** What happened and what the user can do. */
internal fun WatchListScope.hint(
    texts: WatchTexts,
    words: StateWords,
    isAnnounced: Boolean = false,
) {
    title(text = texts.textOf(words.title), mark = words.mark, isAnnounced = isAnnounced)
    words.hint?.let { text(texts.textOf(it)) }
}

internal fun WatchListScope.openOnPhone(
    texts: WatchTexts,
    onOpen: () -> Unit,
) = button(texts.textOf(R.string.watch_open), onClick = onOpen)
