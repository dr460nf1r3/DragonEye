package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButton
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.belowBar
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.layout.readableWidth
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.backup.BackupActions
import org.dr460nf1r3.dragoneye.feature.settings.backup.BackupSection
import org.dr460nf1r3.dragoneye.feature.settings.backup.CreateBackupViewModel
import org.dr460nf1r3.dragoneye.feature.settings.backup.CreateSheet
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoreSheet
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoreViewModel
import org.dr460nf1r3.dragoneye.feature.settings.backup.actions
import org.dr460nf1r3.dragoneye.feature.settings.backup.calls
import org.dr460nf1r3.dragoneye.feature.settings.backup.rememberFilePicker
import org.dr460nf1r3.dragoneye.feature.settings.offline.SavedData
import org.dr460nf1r3.dragoneye.feature.settings.offline.SavedDataSwitch
import org.dr460nf1r3.dragoneye.feature.settings.offline.SavedDataViewModel
import org.dr460nf1r3.dragoneye.feature.settings.update.ChangesSheet
import org.dr460nf1r3.dragoneye.feature.settings.update.ShownChanges
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateActions
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateSection
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateViewModel
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdatesState

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenProfile: (ProfileId) -> Unit,
    onAddProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    offline: SavedDataViewModel = hiltViewModel(),
    updateModel: UpdateViewModel = hiltViewModel(),
    create: CreateBackupViewModel = hiltViewModel(),
    restore: RestoreViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val savedData by offline.state.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val createPage by create.page.collectAsStateWithLifecycle()
    val restoreState by restore.state.collectAsStateWithLifecycle()
    val updates by updateModel.state.collectAsStateWithLifecycle()
    var shown by rememberSaveable { mutableStateOf<ShownChanges?>(null) }
    val opener = addressOpener()
    val chooseBackup = rememberFilePicker(onChoose = restore::read, onNoPicker = restore::reportNoPicker)
    LifecycleResumeEffect(Unit) {
        viewModel.checkScreenLock()
        offline.measure()
        onPauseOrDispose {}
    }
    SettingsScreen(
        state = state,
        savedData = savedData,
        updates = updates,
        actions =
            SettingsActions(
                onBack = onBack,
                onOpenProfile = onOpenProfile,
                onAddProfile = onAddProfile,
                onOpenNotifications = onOpenNotifications,
                onOfflineChange = offline::setOn,
                onDeleteOffline = offline::delete,
                onAppLockChange = viewModel::setAppLock,
                appearance = AppearanceActions(viewModel::setThemeMode, viewModel::setThemeColors),
                backup = BackupActions(onCreate = create::open, onRestore = chooseBackup),
                updates =
                    UpdateActions(
                        onChoose = updateModel::choose,
                        onCheck = updateModel::check,
                        onOpenChanges = { shown = it },
                        onOpenPage = opener::open,
                    ),
            ),
        modifier = modifier,
        content = content,
    )
    val changes = if (shown == ShownChanges.NEWEST) updates?.notice?.changes else updateModel.ownChanges
    if (shown != null && changes != null) {
        ChangesSheet(changes = changes, onDismiss = { shown = null }, onOpenPage = opener::open)
    }
    CreateSheet(createPage, create.calls())
    restoreState.page?.let { page ->
        RestoreSheet(page, restore.actions(chooseBackup), restore::close)
    }
}

/** The [updates] are null until the phone has read them. The [content] is the section of another feature. */
@Composable
internal fun SettingsScreen(
    state: SettingsState,
    savedData: SavedData?,
    updates: UpdatesState?,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val scroll = rememberBarScroll()
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.settings_title),
                scroll = scroll,
                onBack = actions.onBack,
            )
        },
        floatingActionButton = {
            AddButton(stringResource(R.string.settings_add_profile), actions.onAddProfile)
        },
        modifier = modifier.barScroll(scroll),
    ) { insets ->
        when (state) {
            SettingsState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is SettingsState.Content -> {
                SettingsList(
                    state = state,
                    savedData = savedData,
                    updates = updates,
                    insets = insets,
                    actions = actions,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun SettingsList(
    state: SettingsState.Content,
    savedData: SavedData?,
    updates: UpdatesState?,
    insets: PaddingValues,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val list = rememberLazyListState()
    LazyColumn(
        state = list,
        contentPadding = screenPadding(insets, buttonHeight = AddButtonHeight),
        modifier =
            modifier
                .belowBar(list)
                .padding(top = insets.calculateTopPadding())
                .readableWidth()
                .fillMaxSize(),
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
                onClick = { actions.onOpenProfile(profile.id) },
                modifier = Modifier.gapAbove(index, ListItemDefaults.SegmentedGap),
            )
        }
        item { SectionHeading(stringResource(R.string.settings_notifications), Modifier.headingItem(isFirst = false)) }
        item { NotificationsRow(actions.onOpenNotifications) }
        item { content() }
        if (savedData != null) {
            item { SectionHeading(stringResource(R.string.settings_offline), Modifier.headingItem(isFirst = false)) }
            item { SavedDataSwitch(savedData, actions.onOfflineChange, actions.onDeleteOffline) }
        }
        item { SectionHeading(stringResource(R.string.settings_appearance), Modifier.headingItem(isFirst = false)) }
        item { AppearanceChoices(state.appearance, actions.appearance) }
        item { LanguageRow(Modifier.padding(top = MaterialTheme.spacing.partGap)) }
        item { SectionHeading(stringResource(R.string.settings_security), Modifier.headingItem(isFirst = false)) }
        item { AppLockRow(option = state.appLock, refusal = state.refusal, onChange = actions.onAppLockChange) }
        item { SectionHeading(stringResource(R.string.settings_backup), Modifier.headingItem(isFirst = false)) }
        item { BackupSection(actions.backup) }
        updates?.let { known ->
            item { SectionHeading(stringResource(R.string.settings_updates), Modifier.headingItem(isFirst = false)) }
            item { UpdateSection(known, actions.updates) }
        }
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
            savedData = SavedData(isOn = true, size = 3_400_000),
            updates = UpdatesState(installed = "1.2.0", isOn = true),
            actions = SettingsActions(),
        )
    }
}
