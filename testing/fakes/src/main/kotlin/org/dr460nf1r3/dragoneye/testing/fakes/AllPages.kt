package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.single
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MAX_PAGES = 1_000

/** Reads page by page until the oldest line, like a user who scrolls to the end of the list. */
suspend fun LogSource.allPages(
    profile: Profile,
    query: LogQuery,
): LogPaging {
    var paging = LogPaging(query)
    var next = paging.next
    var pages = 0
    while (next != null) {
        check(pages++ < MAX_PAGES) { "The paging does not come to an end" }
        paging = paging.with(lines(profile, next).single().expectSuccess())
        next = paging.next
    }
    return paging
}
