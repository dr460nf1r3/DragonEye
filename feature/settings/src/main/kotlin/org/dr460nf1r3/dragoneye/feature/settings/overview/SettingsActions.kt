package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.settings.backup.BackupActions
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateActions

@Immutable
internal data class SettingsActions(
    val onBack: () -> Unit = {},
    val onOpenProfile: (ProfileId) -> Unit = {},
    val onAddProfile: () -> Unit = {},
    val onOpenNotifications: () -> Unit = {},
    val onOfflineChange: (Boolean) -> Unit = {},
    val onDeleteOffline: () -> Unit = {},
    val onAppLockChange: (Boolean) -> Unit = {},
    val appearance: AppearanceActions = AppearanceActions(),
    val backup: BackupActions = BackupActions(),
    val updates: UpdateActions = UpdateActions(),
)
