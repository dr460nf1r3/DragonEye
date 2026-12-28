package org.dr460nf1r3.dragoneye.wear.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.wear.compose.foundation.AmbientModeManager
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import dagger.hilt.android.AndroidEntryPoint
import org.dr460nf1r3.dragoneye.wear.app.action.ActionViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsViewModel
import org.dr460nf1r3.dragoneye.wear.app.place.PlacesViewModel

// The ambient mode needs a library of the system that is optional in the manifest. Compose fails without it.
private val hasWearSdk =
    try {
        Class.forName("com.google.wear.Sdk")
        true
    } catch (_: ClassNotFoundException) {
        false
    }

@Composable
internal fun rememberAmbient(): AmbientModeManager? = if (hasWearSdk) rememberAmbientModeManager() else null

@AndroidEntryPoint
class WatchActivity : ComponentActivity() {
    private val places: PlacesViewModel by viewModels()
    private val alerts: AlertsViewModel by viewModels()
    private val action: ActionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalAmbientModeManager provides rememberAmbient()) {
                WatchApp(places, alerts, action)
            }
        }
    }
}
