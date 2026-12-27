package org.dr460nf1r3.dragoneye.shell

import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey

/** The app has one destination in milestone 1, so the second one is an example. */
internal val TWO_DESTINATIONS =
    Destinations(
        Destinations.DEFAULT.all +
            TopLevelDestination(key = SettingsKey, label = R.string.app_unlock, icon = R.drawable.app_lock),
    )
