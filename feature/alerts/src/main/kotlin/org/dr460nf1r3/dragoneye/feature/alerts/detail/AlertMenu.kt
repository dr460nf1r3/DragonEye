package org.dr460nf1r3.dragoneye.feature.alerts.detail

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.share.ShareContent
import org.dr460nf1r3.dragoneye.core.ui.share.rememberSharing
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.dataFrom
import org.dr460nf1r3.dragoneye.core.ui.time.text
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import java.time.Instant
import java.time.ZoneId
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The actions that have no place on the page of an alert. */
@Composable
internal fun AlertMenu(
    state: AlertDetailState.Content,
    zone: ZoneId,
) {
    val alert = state.alert ?: return
    val sharing = rememberSharing<Alert>()
    val text = alert.sharedText(silence = state.silences.longest(), readAt = state.loaded.time.readAt, zone = zone)
    val content = ShareContent.Words(title = shownAlertName(alert.name), text = text)
    val share = {
        sharing.ask(alert)
        sharing.open(content)
    }
    OverflowMenu(
        Menu(listOf(Menu.Entry(stringResource(R.string.alerts_share), share, icon = Icons.drawable.ui_share))),
    )
}

/**
 * What the page shows, for a reader without the app. The address behind a button is not visible there, so neither that
 * of the rule nor that of a link is in the text.
 */
@Composable
@ReadOnlyComposable
internal fun Alert.sharedText(
    silence: Silence?,
    readAt: Instant,
    zone: ZoneId,
): String {
    val resources = LocalResources.current
    val state = quietReason(silence, datedTime(zone)) ?: stringResource(R.string.alerts_active)
    val head =
        listOf(
            shownAlertName(name),
            stringResource(R.string.alerts_state, state),
            stringResource(R.string.alerts_started, timeText(zone).moment(startedAt)),
            dataFrom(readAt, zone),
            zone.text(),
        )
    val parts =
        listOf(
            head,
            resources.listing(R.string.alerts_labels, labels),
            resources.listing(R.string.alerts_annotations, annotations.filterValues { !it.isLink }),
        )
    return parts.filter { it.isNotEmpty() }.joinToString("\n\n") { it.joinToString("\n") }
}

// No moment is near to the start of time, so each one has its date.
private fun datedTime(zone: ZoneId) = ShownTime(now = Instant.EPOCH, zone = zone)

private fun Resources.listing(
    @StringRes title: Int,
    values: Map<String, String>,
): List<String> =
    if (values.isEmpty()) {
        emptyList()
    } else {
        listOf(getString(title)) +
            values.map { (name, value) -> getString(Icons.string.ui_name_and_value, name, value) }
    }
