package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey

/** The [login] is read with each tap, because the active profile can change. */
internal fun Navigator.alertLinks(login: () -> NavKey): AlertLinks =
    AlertLinks(
        onOpenSettings = { open(SettingsKey) },
        onSignIn = { open(login()) },
        onOpenSilences = { open(SilenceListKey) },
        onOpenSilence = { open(SilenceFormKey(silence = it.value)) },
        onEditNewSilence = { open(SilenceFormKey(fingerprint = it.value)) },
        onOpenHistory = { open(HistoryKey(it?.value)) },
    )

internal fun Navigator.openAlert(fingerprint: Fingerprint) = open(AlertKey(fingerprint.value))
