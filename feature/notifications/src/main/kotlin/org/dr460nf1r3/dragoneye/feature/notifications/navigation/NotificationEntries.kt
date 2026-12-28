package org.dr460nf1r3.dragoneye.feature.notifications.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsRoute

/** [onEditProfile] opens the page of the active profile, where the user can sign in and change its data. */
fun EntryProviderScope<NavKey>.notificationEntries(
    navigator: Navigator,
    onEditProfile: () -> Unit,
) {
    entry<NotificationSettingsKey> {
        NotificationSettingsRoute(onBack = navigator::back, onEditProfile = onEditProfile)
    }
}
