package org.dr460nf1r3.dragoneye.core.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState

/**
 * The frame of a screen that shows one [ProfileFeed]. The [content] is only there after the first answer, and the
 * [noProfileHint] says why the screen needs a profile.
 */
@Composable
public fun <T> FeedScaffold(
    title: String,
    state: FeedState<T>,
    noProfileHint: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable (FeedState.Loaded<T>, PaddingValues) -> Unit,
) {
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            ScreenTopBar(
                title = title,
                scrollBehavior = behavior,
                subtitle = subtitle,
                time = (state as? FeedState.Loaded)?.time,
                onBack = onBack,
            )
        },
    ) { insets ->
        when (state) {
            FeedState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is FeedState.Failed -> {
                Box(Modifier.padding(insets)) { ErrorState(state.error, onRetry = onRefresh, onSignIn = onSignIn) }
            }

            FeedState.NoProfile -> {
                EmptyState(
                    title = stringResource(R.string.ui_no_profile),
                    explanation = noProfileHint,
                    modifier = Modifier.padding(insets),
                )
            }

            is FeedState.Loaded -> {
                content(state, insets)
            }
        }
    }
}
