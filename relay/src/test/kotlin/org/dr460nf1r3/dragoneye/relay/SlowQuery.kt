package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation.NOT_MATCHES
import java.time.Duration

private val NONE = LabelMatcher(name = "text", value = "none")

/** Finds nothing in the rows of [saveSlowRows], and needs many seconds for this. */
internal val SLOW =
    LAST_DAY
        .copy(matchers = List(8) { LabelMatcher(name = "text", value = "(a|b|ab|$it)*c", NOT_MATCHES) } + NONE)

/** They are older than the other samples, so a page of one entry does not need them. */
internal suspend fun OccurrenceStore.saveSlowRows() {
    val text = "ab".repeat(2_000)
    val rows = List(2_000) { firing("Slow$it", minutesAgo = 120).copy(labels = mapOf("text" to text)) }
    save(rows, now = NOW - Duration.ofHours(1))
}
