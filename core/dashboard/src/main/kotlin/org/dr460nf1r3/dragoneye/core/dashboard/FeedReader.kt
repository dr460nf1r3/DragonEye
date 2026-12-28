package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed

/** Reads a feed from a server that does not belong to the stack, so it never sends a credential of a profile. */
public fun interface FeedReader {
    /** Asks no host that is not one of the permitted [hosts], also not after a redirect. */
    public suspend fun read(
        address: String,
        hosts: Set<String>,
    ): Feed
}
