package org.dr460nf1r3.dragoneye.wear.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import org.dr460nf1r3.dragoneye.wear.app.action.ActionViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsViewModel
import org.dr460nf1r3.dragoneye.wear.app.place.PlacesViewModel

@AndroidEntryPoint
class WatchActivity : ComponentActivity() {
    private val places: PlacesViewModel by viewModels()
    private val alerts: AlertsViewModel by viewModels()
    private val action: ActionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WatchApp(places, alerts, action) }
    }
}
