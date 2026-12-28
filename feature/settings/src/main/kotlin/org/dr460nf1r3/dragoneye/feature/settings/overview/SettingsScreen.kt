package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButton
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.layout.readableWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenProfile: (ProfileId) -> Unit,
    onAddProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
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
        onOpenNotifications = onOpenNotifications,
        onAppLockChange = viewModel::setAppLock,
        onAppearanceChange = viewModel::setAppearance,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    onBack: () -> Unit,
    onOpenProfile: (ProfileId) -> Unit,
    onAddProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onAppearanceChange: (Appearance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            ScreenTopBar(title = stringResource(R.string.settings_title), scrollBehavior = scroll, onBack = onBack)
        },
        floatingActionButton = {
            AddButton(stringResource(R.string.settings_add_profile), onAddProfile)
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
                    onOpenNotifications = onOpenNotifications,
                    onAppLockChange = onAppLockChange,
                    onAppearanceChange = onAppearanceChange,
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
    onOpenNotifications: () -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onAppearanceChange: (Appearance) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = screenPadding(insets, buttonHeight = AddButtonHeight),
        modifier = modifier.padding(top = insets.calculateTopPadding()).readableWidth().fillMaxSize(),
    ) {
        item { SectionHeading(stringResource(R.string.settings_profiles), Modifier.headingItem(isFirst = true)) }
        if (state.profiles.isEmpty()) {
            item { Text(stringResource(R.string.settings_no_profile)) }
        }
        itemsIndexed(state.profiles, key = { _, profile -> profile.id.value }) { index, profile ->
            ProfileRow(
                profile = profile,
                index = index,
                count = state.profiles.size,
                onClick = { onOpenProfile(profile.id) },
                modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
            )
        }
        item { SectionHeading(stringResource(R.string.settings_notifications), Modifier.headingItem(isFirst = false)) }
        item { NotificationsRow(onOpenNotifications) }
        item { SectionHeading(stringResource(R.string.settings_appearance), Modifier.headingItem(isFirst = false)) }
        item { AppearanceChoices(state.appearance, onAppearanceChange) }
        item { LanguageRow(Modifier.padding(top = MaterialTheme.spacing.partGap)) }
        item { SectionHeading(stringResource(R.string.settings_security), Modifier.headingItem(isFirst = false)) }
        item { AppLockRow(option = state.appLock, refusal = state.refusal, onChange = onAppLockChange) }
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
            onOpenNotifications = {},
            onAppLockChange = {},
            onAppearanceChange = {},
        )
    }
}
