package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.Profile

/** Offers what fits at the cursor of a query. Each language has its own. */
public interface QueryCompletion {
    /** The entries that have the typed text in them, and first those that start with it. */
    public suspend fun complete(
        profile: Profile,
        request: CompletionRequest,
    ): CompletionList
}
