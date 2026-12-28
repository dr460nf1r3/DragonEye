package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.navigation3.runtime.NavKey

/**
 * A screen with queries. These can name hosts, tenants and services, so the app shell removes the state of the screen
 * and opens [empty] in its place when another user or another profile follows.
 */
public interface QueryScreenKey : NavKey {
    /** The screen without the query that a link gave it. */
    public val empty: NavKey
}
