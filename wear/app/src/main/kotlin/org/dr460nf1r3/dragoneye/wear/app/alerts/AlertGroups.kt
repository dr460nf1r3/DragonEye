package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.wear.app.action.words
import org.dr460nf1r3.dragoneye.wear.app.look.TextLine
import org.dr460nf1r3.dragoneye.wear.app.look.TextLook
import org.dr460nf1r3.dragoneye.wear.app.look.WatchListScope
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTexts
import org.dr460nf1r3.dragoneye.wear.tile.StateWords
import org.dr460nf1r3.dragoneye.wear.tile.reason
import org.dr460nf1r3.dragoneye.wear.tile.words
import java.time.Instant

/** The alerts of several profiles, each group below the name of its profile. */
internal fun WatchListScope.groups(
    texts: WatchTexts,
    shown: AlertsState.Shown,
    reactions: AlertsReactions,
) {
    shown.problem?.let { trouble(texts, it.words) }
    shown.groups.forEach { state ->
        profile(name = shown.data.nameOf(state, texts), lines = state.linesIn(texts, shown.now))
        if (state is WatchState.Known) {
            if (state.counts.isEmpty()) text(texts.textOf(state.words.title)) else part(texts, state)
            alerts(texts = texts, state = state, now = shown.now, isInGroup = true, reactions = reactions)
        }
    }
    end(texts, shown.groups, reactions.onPhone)
}

private fun WatchState.linesIn(
    texts: WatchTexts,
    now: Instant,
): List<TextLine> =
    if (this is WatchState.Known) {
        listOfNotNull(ageIn(texts, now), (this as? WatchState.Old)?.reason?.lineIn(texts))
    } else {
        listOf(words.lineIn(texts))
    }

private fun StateWords.lineIn(texts: WatchTexts) =
    TextLine(texts.textOf(title), if (mark == Severity.WARNING) TextLook.ALARM else TextLook.QUIET)
