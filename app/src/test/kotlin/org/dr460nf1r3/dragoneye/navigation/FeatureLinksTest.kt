package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureLinksTest {
    private val alert = Fingerprint("a1")

    @Test
    fun `each link of the alerts opens its screen`() {
        var login = ProfileKey("home")
        val backStack = mutableListOf<NavKey>(AlertListKey)
        val links = BackStackNavigator(backStack).alertLinks { login }

        login = ProfileKey("work")
        links.onSignIn()
        links.onOpenSettings()
        links.onOpenSilences()
        links.onOpenSilence(SilenceId("s1"))
        links.onEditNewSilence(alert)
        links.onOpenHistory(alert)
        links.onOpenHistory(null)

        val expected =
            listOf(
                AlertListKey,
                ProfileKey("work"),
                SettingsKey,
                SilenceListKey,
                SilenceFormKey(silence = "s1"),
                SilenceFormKey(fingerprint = "a1"),
                HistoryKey(fingerprint = "a1"),
                HistoryKey(),
            )
        assertEquals(expected, backStack)
    }

    @Test
    fun `an alert opens from the silences and the history`() {
        val backStack = mutableListOf<NavKey>(SilenceListKey)
        BackStackNavigator(backStack).openAlert(alert)

        assertEquals(listOf(SilenceListKey, AlertKey("a1")), backStack)
    }
}
