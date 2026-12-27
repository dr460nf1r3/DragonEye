package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.feature.query.R

/** The frame of a screen with one list. The [content] is only there after the first answer. */
@Composable
internal fun <T> ListingScaffold(
    @StringRes title: Int,
    listing: Listing<T>,
    actions: ListingActions,
    modifier: Modifier = Modifier,
    content: @Composable (Listing.Loaded<T>, PaddingValues) -> Unit,
) {
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                navigationIcon = { BackButton(onClick = actions.onBack) },
                title = { Text(stringResource(title)) },
                scrollBehavior = behavior,
            )
        },
    ) { insets ->
        if (listing is Listing.Loaded) {
            content(listing, insets)
        } else {
            Box(Modifier.padding(insets)) { NoContent(listing, actions) }
        }
    }
}

@Composable
private fun NoContent(
    listing: Listing<*>,
    actions: ListingActions,
) {
    when (listing) {
        is Listing.Loaded, Listing.Loading -> {
            LoadingState()
        }

        is Listing.Failed -> {
            ErrorState(error = listing.error, onRetry = actions.onRefresh, onSignIn = actions.onSignIn)
        }

        Listing.NoProfile -> {
            EmptyState(
                title = stringResource(R.string.targets_no_profile),
                explanation = stringResource(R.string.targets_no_profile_hint),
            )
        }
    }
}
