package org.dr460nf1r3.dragoneye.feature.query.target.listing

/** What each list can do, no matter what is in it. */
internal data class ListingActions(
    val onBack: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onClearFilter: () -> Unit = {},
)
