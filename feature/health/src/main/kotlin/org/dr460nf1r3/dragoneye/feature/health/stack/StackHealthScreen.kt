package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedScaffold
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.health.R
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun StackHealthScreen(
    state: FeedState<ProfileHealth>,
    zone: ZoneId,
    actions: StackHealthActions,
    modifier: Modifier = Modifier,
) {
    FeedScaffold(
        title = stringResource(R.string.health_title),
        state = state,
        noProfileHint = stringResource(R.string.health_no_profile_hint),
        onBack = actions.onBack,
        onRefresh = actions.onRefresh,
        onSignIn = actions.onSignIn,
        modifier = modifier,
        subtitle = (state as? FeedState.Loaded)?.run { content.profile },
    ) { loaded, insets ->
        ServiceGrid(loaded = loaded, zone = zone, actions = actions, insets = insets)
    }
}

@PreviewLightDark
@Composable
private fun StackHealthScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        StackHealthScreen(state = FeedState.NoProfile, zone = ZoneOffset.UTC, actions = StackHealthActions())
    }
}
