package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedScaffold
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.feature.query.R

/** The frame of a screen with one list. */
@Composable
internal fun <T> ListingScaffold(
    @StringRes title: Int,
    listing: FeedState<T>,
    actions: ListingActions,
    modifier: Modifier = Modifier,
    content: @Composable (FeedState.Loaded<T>, PaddingValues) -> Unit,
) {
    FeedScaffold(
        title = stringResource(title),
        state = listing,
        noProfileHint = stringResource(R.string.listing_no_profile_hint),
        onBack = actions.onBack,
        onRefresh = actions.onRefresh,
        onSignIn = actions.onSignIn,
        modifier = modifier,
        content = content,
    )
}
