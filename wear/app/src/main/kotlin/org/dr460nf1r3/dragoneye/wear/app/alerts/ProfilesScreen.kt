package org.dr460nf1r3.dragoneye.wear.app.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.wear.app.R
import org.dr460nf1r3.dragoneye.wear.app.look.WatchList
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.look.rememberWatchTexts

@Composable
internal fun ProfilesScreen(
    state: AlertsState,
    onChoose: (ProfileId) -> Unit,
) {
    val texts = rememberWatchTexts()
    WatchList(edge = null) {
        title(texts.textOf(R.string.watch_profiles))
        if (state is AlertsState.Shown) {
            state.sortedProfiles.forEach { alerts ->
                val isChosen = alerts.profile == state.alerts.profile
                choice(state.nameOf(texts, alerts), isChosen) { onChoose(alerts.profile) }
            }
        }
    }
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
internal fun ProfilesScreenPreview() {
    WatchTheme { ProfilesScreen(PREVIEW_ALERTS) {} }
}
