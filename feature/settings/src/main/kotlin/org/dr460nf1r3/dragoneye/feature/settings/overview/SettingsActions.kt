package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Immutable
internal data class SettingsActions(
    val onBack: () -> Unit = {},
    val onOpenProfile: (ProfileId) -> Unit = {},
    val onAddProfile: () -> Unit = {},
    val onOpenNotifications: () -> Unit = {},
    val onOfflineChange: (Boolean) -> Unit = {},
    val onDeleteOffline: () -> Unit = {},
    val onAppLockChange: (Boolean) -> Unit = {},
    val onAppearanceChange: (Appearance) -> Unit = {},
)
