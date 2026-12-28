package org.dr460nf1r3.dragoneye.wear.app.look

import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd

/** What happened and what the user can do. */
internal fun WatchListScope.hint(
    texts: WatchTexts,
    end: PhoneEnd,
    isAnnounced: Boolean = false,
) {
    title(text = texts.textOf(end.title), mark = end.mark, isAnnounced = isAnnounced)
    text(texts.textOf(end.hint))
}

private val PhoneEnd.mark: Severity
    get() =
        when {
            isWanted -> Severity.OK
            this == PhoneEnd.NOTHING_TO_DO -> Severity.INFO
            else -> Severity.WARNING
        }

internal fun WatchListScope.openOnPhone(
    texts: WatchTexts,
    onOpen: () -> Unit,
) = button(texts.textOf(R.string.watch_open), onClick = onOpen)
