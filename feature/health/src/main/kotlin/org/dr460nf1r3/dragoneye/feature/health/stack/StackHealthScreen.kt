package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.health.R
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
internal fun StackHealthScreen(
    state: StackHealthState,
    zone: ZoneId,
    actions: StackHealthActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = { TopBar((state as? StackHealthState.Loaded)?.profile, scroll, actions.onBack) },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            StackHealthState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            StackHealthState.NoProfile -> {
                EmptyState(
                    title = stringResource(R.string.health_no_profile),
                    explanation = stringResource(R.string.health_no_profile_hint),
                    modifier = Modifier.padding(insets),
                )
            }

            is StackHealthState.Loaded -> {
                ServiceGrid(state = state, zone = zone, actions = actions, insets = insets)
            }
        }
    }
}

@Composable
private fun TopBar(
    profile: String?,
    scroll: TopAppBarScrollBehavior,
    onBack: () -> Unit,
) {
    MediumFlexibleTopAppBar(
        title = { Text(stringResource(R.string.health_title)) },
        subtitle = profile?.let { name -> { Text(name) } },
        navigationIcon = { BackButton(onBack) },
        scrollBehavior = scroll,
    )
}

@PreviewLightDark
@Composable
private fun StackHealthScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        StackHealthScreen(state = StackHealthState.NoProfile, zone = ZoneOffset.UTC, actions = StackHealthActions())
    }
}
