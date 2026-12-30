package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import java.time.Instant

/** The request for the place of the `^` in the [marked] query. */
internal fun requestAt(marked: String): CompletionRequest =
    CompletionRequest(
        query = marked.replace(oldValue = "^", newValue = ""),
        cursor = marked.indexOf('^'),
        range = TimeRange(start = Instant.ofEpochSecond(0), end = Instant.ofEpochSecond(60)),
        history = List(12) { "query_$it" },
    )

/** Takes the [entry] at the place of the `^` in the [marked] query. The [expected] one has a `^` at the new cursor. */
internal suspend fun QueryCompletion.assertEdit(
    marked: String,
    entry: String,
    expected: String,
) {
    val request = requestAt(marked)
    val list = complete(SAMPLE_PROFILE.copy(lokiUid = "loki"), request)
    val edit = list.insert(list.entries.single { it.label == entry }, request.query)

    assertEquals(expected, edit.query.replaceRange(edit.cursor, edit.cursor, "^"))
}
