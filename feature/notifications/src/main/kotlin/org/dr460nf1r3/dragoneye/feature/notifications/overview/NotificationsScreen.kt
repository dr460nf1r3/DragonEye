package org.dr460nf1r3.dragoneye.feature.notifications.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.permission.NotificationPermission
import org.dr460nf1r3.dragoneye.feature.notifications.permission.PermissionCard
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Distributors
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSections
import org.dr460nf1r3.dragoneye.feature.notifications.profile.ProfileSettings
import org.dr460nf1r3.dragoneye.feature.notifications.profile.PushStatus
import org.dr460nf1r3.dragoneye.feature.notifications.profile.Receivers
import org.dr460nf1r3.dragoneye.feature.notifications.rules.RuleSections
import java.time.ZoneId
import java.time.ZoneOffset

private val TWO_COLUMNS = 840.dp

@Composable
internal fun NotificationsScreen(
    state: NotificationSettingsState,
    permission: NotificationPermission,
    zone: ZoneId,
    actions: NotificationSettingsActions,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbars = remember { SnackbarHostState() }
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.notifications_title),
                scrollBehavior = scroll,
                onBack = actions.onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { insets ->
        when (state) {
            NotificationSettingsState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is NotificationSettingsState.Content -> {
                ProblemMessage(state.problem, snackbars, actions.onForgetProblem)
                Sections(
                    state = state,
                    permission = permission,
                    zone = zone,
                    actions = actions,
                    insets = insets,
                )
            }
        }
    }
}

@Composable
private fun Sections(
    state: NotificationSettingsState.Content,
    permission: NotificationPermission,
    zone: ZoneId,
    actions: NotificationSettingsActions,
    insets: PaddingValues,
) {
    val profile: @Composable (Modifier) -> Unit = { modifier ->
        if (state.profile == null) {
            Text(stringResource(R.string.notifications_no_profile), modifier)
        } else {
            ProfileSections(settings = state.profile, zone = zone, actions = actions, modifier = modifier)
        }
    }
    val rules: @Composable (Modifier) -> Unit = { modifier ->
        RuleSections(
            rules = state.rules,
            isAppLockEnabled = state.isAppLockEnabled,
            onChange = actions.onChangeRules,
            modifier = modifier,
        )
    }
    BoxWithConstraints {
        val isWide = maxWidth >= TWO_COLUMNS
        ScreenColumn(insets, gap = MaterialTheme.spacing.sectionGap, isInColumns = isWide) {
            if (permission != NotificationPermission.GRANTED) {
                PermissionCard(
                    isRefused = permission == NotificationPermission.REFUSED,
                    onAsk = actions.onAskPermission,
                )
            }
            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) {
                    profile(Modifier.weight(1f))
                    rules(Modifier.weight(1f))
                }
            } else {
                profile(Modifier)
                rules(Modifier)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NotificationsScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        NotificationsScreen(
            state =
                NotificationSettingsState.Content(
                    profile =
                        ProfileSettings(
                            name = "Home",
                            hasRelay = false,
                            status = PushStatus.Polling(minutes = 30),
                            pollingMinutes = 30,
                            choice = PushChoice.AUTOMATIC,
                            receivers = Receivers.Loaded(listOf("default", "pager")),
                            chosenReceivers = setOf("pager"),
                            distributors = Distributors(installed = emptyList(), current = null),
                            ways = emptySet(),
                        ),
                    rules = NotificationRules(),
                    isAppLockEnabled = false,
                ),
            permission = NotificationPermission.GRANTED,
            zone = ZoneOffset.UTC,
            actions = NotificationSettingsActions(),
        )
    }
}
