package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.R

private val SPACE_FOR_BUTTON = 96.dp

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenProfile: (ProfileId) -> Unit,
    onAddProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.checkScreenLock()
        onPauseOrDispose {}
    }
    SettingsScreen(
        state = state,
        onBack = onBack,
        onOpenProfile = onOpenProfile,
        onAddProfile = onAddProfile,
        onAppLockChange = viewModel::setAppLock,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    onBack: () -> Unit,
    onOpenProfile: (ProfileId) -> Unit,
    onAddProfile: () -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = { BackButton(onBack) },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddProfile,
                icon = { Icon(painterResource(R.drawable.settings_add), contentDescription = null) },
                text = { Text(stringResource(R.string.settings_add_profile)) },
            )
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            SettingsState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is SettingsState.Content -> {
                SettingsList(
                    state = state,
                    insets = insets,
                    onOpenProfile = onOpenProfile,
                    onAppLockChange = onAppLockChange,
                )
            }
        }
    }
}

@Composable
private fun SettingsList(
    state: SettingsState.Content,
    insets: PaddingValues,
    onOpenProfile: (ProfileId) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = insets.calculateTopPadding(),
                bottom = insets.calculateBottomPadding() + SPACE_FOR_BUTTON,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item { SectionTitle(stringResource(R.string.settings_profiles)) }
        if (state.profiles.isEmpty()) {
            item { Text(stringResource(R.string.settings_no_profile)) }
        }
        itemsIndexed(state.profiles, key = { _, profile -> profile.id.value }) { index, profile ->
            ProfileRow(
                profile = profile,
                index = index,
                count = state.profiles.size,
                onClick = { onOpenProfile(profile.id) },
            )
        }
        item { SectionTitle(stringResource(R.string.settings_security)) }
        item { AppLockRow(option = state.appLock, onChange = onAppLockChange) }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        SettingsScreen(
            state =
                SettingsState.Content(
                    profiles =
                        listOf(
                            ProfileSummary(
                                id = ProfileId("home"),
                                name = "Home",
                                isActive = true,
                                session =
                                    SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null)),
                            ),
                        ),
                    appLock = AppLockOption.ON,
                ),
            onBack = {},
            onOpenProfile = {},
            onAddProfile = {},
            onAppLockChange = {},
        )
    }
}
