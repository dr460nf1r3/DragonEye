package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.offline.BackgroundRefresh
import org.dr460nf1r3.dragoneye.feature.settings.offline.RefreshSection

/** The [onBack] is null when the list of the profiles is next to this screen. */
@Composable
internal fun ProfileScreen(
    state: ProfileState,
    login: LoginState,
    refresh: BackgroundRefresh?,
    onRefreshChange: ((ProfileOffline) -> ProfileOffline) -> Unit,
    onAction: (ProfileAction) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    val content = state as? ProfileState.Content
    Scaffold(
        topBar = {
            ProfileTopBar(
                hasActions = content != null,
                onEdit = { onAction(ProfileAction.Edit) },
                onDelete = { isDeleting = true },
                onBack = onBack,
            )
        },
        modifier = modifier,
    ) { insets ->
        when (state) {
            ProfileState.Loading, ProfileState.Deleted -> {
                LoadingState(Modifier.padding(insets))
            }

            is ProfileState.Content -> {
                ProfileContent(
                    state = state,
                    login = login,
                    refresh = refresh,
                    onRefreshChange = onRefreshChange,
                    onAction = onAction,
                    insets = insets,
                )
            }
        }
    }
    if (isDeleting && content != null) {
        DeleteDialog(
            name = content.profile.name,
            onConfirm = {
                isDeleting = false
                onAction(ProfileAction.Delete)
            },
            onDismiss = { isDeleting = false },
        )
    }
}

@Composable
private fun ProfileContent(
    state: ProfileState.Content,
    login: LoginState,
    refresh: BackgroundRefresh?,
    onRefreshChange: ((ProfileOffline) -> ProfileOffline) -> Unit,
    onAction: (ProfileAction) -> Unit,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    ScreenColumn(insets, modifier, gap = MaterialTheme.spacing.sectionGap) {
        SessionHeader(
            state = state,
            login = login,
            onSignIn = { onAction(ProfileAction.SignIn) },
            onSubmit = { onAction(ProfileAction.Submit(it)) },
        )
        KeyMissingCard(state.isKeyMissing, onReplace = { onAction(ProfileAction.ReplaceKey) })
        state.problem?.let { ErrorCard(error = it, onRetry = null, onSignIn = {}) }
        LoginEndCard(login, state.profile.login, onSignIn = { onAction(ProfileAction.SignIn) })
        SourcesSection(
            sources = state.sources,
            profile = state.profile,
            onChoosePrometheus = { onAction(ProfileAction.ChoosePrometheus(it)) },
            onChooseAlertmanager = { onAction(ProfileAction.ChooseAlertmanager(it)) },
            onChooseLoki = { onAction(ProfileAction.ChooseLoki(it)) },
            onReload = { onAction(ProfileAction.ReloadSources) },
            onSignIn = { onAction(ProfileAction.SignIn) },
        )
        FeedsSection(state.profile, onForbid = { onAction(ProfileAction.ForbidFeed(it)) })
        if (refresh != null && state.session is SessionState.SignedIn) {
            RefreshSection(refresh, onRefreshChange)
        }
        ChipRow {
            if (!state.isActive) {
                SecondButton(stringResource(R.string.settings_activate), onClick = { onAction(ProfileAction.Activate) })
            }
            if (state.session !is SessionState.SignedOut) {
                val text = stringResource(R.string.settings_sign_out)
                val signOut = { onAction(ProfileAction.SignOut) }
                if (state.isActive) SecondButton(text, signOut) else OtherButton(text, signOut)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ProfileScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ProfileScreen(
            state =
                ProfileState.Content(
                    profile =
                        Profile(
                            id = ProfileId("home"),
                            name = "Home",
                            login = LoginMethod.Password,
                            grafanaUrl = "https://grafana.example.org",
                            prometheusUid = "main",
                            alertmanagerUid = null,
                            relayUrl = null,
                            areUserCertificatesTrusted = false,
                        ),
                    isActive = false,
                    session = SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null)),
                    sources =
                        SourcesState.Loaded(
                            prometheus =
                                listOf(
                                    DataSource(uid = "main", name = "Main", type = "prometheus", isDefault = true),
                                ),
                            alertmanager = emptyList(),
                            loki = emptyList(),
                        ),
                ),
            login = LoginState.Idle,
            refresh = BackgroundRefresh(isPossible = true, choices = ProfileOffline(RefreshInterval.HOUR)),
            onRefreshChange = {},
            onAction = {},
            onBack = {},
        )
    }
}
