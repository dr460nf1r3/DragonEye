package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.counted
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.look.R as LookR

/** What the complication shows. Each type takes the parts that it has space for. */
internal data class ComplicationContent(
    val icon: ComplicationIcon,
    /** At most seven characters. */
    val number: String,
    /** The counts by severity, or the words for a state without them. */
    val words: String,
    /** The parts of the ring with their sizes, the worst first. There is at least one. */
    val parts: Map<Severity, Int>,
    val description: String,
    /** The worst alert. Null for old data, and without the names. */
    val name: String? = null,
    /** Why the counts can be wrong. */
    val doubt: String? = null,
)

internal fun Context.contentOf(overview: WatchOverview): ComplicationContent =
    if (overview.counts.isEmpty()) {
        withoutCounts(overview.state)
    } else {
        counted(
            counts = overview.counts,
            name =
                overview.worst?.takeUnless { overview.isOld }?.let {
                    it.name ?: getString(LookR.string.look_unnamed_alert)
                },
            isOld = overview.isOld,
            doubt = overview.doubt?.let { getString(it.words.title) },
        )
    }

// An old zero is no good news, so it has no number.
private fun Context.withoutCounts(state: WatchState): ComplicationContent {
    val words = getString(state.words.title)
    val isAllClear = state is WatchState.Empty
    return ComplicationContent(
        icon =
            when {
                isAllClear -> ComplicationIcon.CHECK
                state is WatchState.Known -> ComplicationIcon.EYE
                else -> ComplicationIcon.NO_PHONE
            },
        number = if (isAllClear) "0" else getString(R.string.complication_none),
        words = words,
        parts = mapOf((if (isAllClear) Severity.OK else Severity.NEUTRAL) to 1),
        description = words,
    )
}

internal fun Context.counted(
    counts: Map<AlertSeverity, Int>,
    name: String?,
    isOld: Boolean = false,
    doubt: String? = null,
): ComplicationContent {
    val total = counts.values.sum()
    val active = resources.getQuantityString(R.plurals.complication_active, total, total)
    return ComplicationContent(
        icon = ComplicationIcon.EYE,
        number = markDoubt(shorten(total), doubt),
        words = words(counts) { markDoubt(it, doubt) },
        parts = if (isOld) mapOf(Severity.NEUTRAL to 1) else counts.mapKeys { (severity, _) -> severity.look },
        description = sentences(active, words(counts), doubt),
        name = name,
        doubt = doubt,
    )
}

// The mark is at each number, because a watch face can cut the end of the text.
private fun Context.words(
    counts: Map<AlertSeverity, Int>,
    mark: (String) -> String = { it },
): String =
    counts
        .map { (severity, count) -> resources.getQuantityString(severity.counted, count, mark(shorten(count))) }
        .joinToString()

/** A screen reader makes a pause between the [parts]. */
internal fun sentences(vararg parts: String?): String = parts.filterNotNull().joinToString(". ")

private fun Context.markDoubt(
    text: String,
    doubt: String?,
): String = if (doubt == null) text else getString(R.string.complication_doubt_count, text)
