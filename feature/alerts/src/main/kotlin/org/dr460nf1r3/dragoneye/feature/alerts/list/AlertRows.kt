package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.state.isStale
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.rowKey

/** What each row of the list needs. */
@Immutable
internal data class AlertRows(
    val state: AlertListState.Content,
    val running: ActionState,
    val time: ShownTime,
    val actions: AlertListActions,
    val shared: SharedElements?,
)

private fun AlertRows.isSelectedOrNull(row: String): Boolean? =
    if (state.selection.isEmpty()) null else row in state.selection

private fun AlertRows.toggle(rows: Set<String>) = actions.onSelect(state.selection.toggled(rows))

/** The name of the profile, why its alerts are missing or old, and its groups. */
internal fun LazyListScope.profile(
    part: AlertPart,
    rows: AlertRows,
) {
    val id = part.profile.id
    item(key = "profile/${id.value}", contentType = "profile") {
        ProfileHeading(
            part = part,
            onOpen = { rows.actions.links.onOpenProfile(id) },
            modifier = Modifier.itemMotion(this),
        )
    }
    if (part.hasNotice) {
        item(key = "problem/${id.value}", contentType = "problem") {
            ProfileNotice(
                state = part.state,
                onRefresh = rows.actions.onRefresh,
                onSignIn = { rows.actions.links.onOpenProfile(id) },
                modifier = Modifier.itemMotion(this),
            )
        }
    }
    groups(part, rows)
}

internal fun LazyListScope.groups(
    part: AlertPart,
    rows: AlertRows,
) {
    val loaded = part.state as? AlertFeed.State.Loaded ?: return
    val isBelowName = rows.state.isTogether && !part.hasNotice
    part.groups.forEachIndexed { index, group ->
        group(group = group, loaded = loaded, rows = rows, isFirst = isBelowName && index == 0)
    }
}

private fun LazyListScope.group(
    group: AlertGroup,
    loaded: AlertFeed.State.Loaded,
    rows: AlertRows,
    isFirst: Boolean,
) {
    val profile = loaded.profile.id
    val onEvent = rows.actions.onEvent
    val keys = group.alerts.mapTo(mutableSetOf(), loaded::rowKey)
    val selection = rows.state.selection
    item(key = "group/${profile.value}/${group.labels}", contentType = "group") {
        GroupHeading(
            group = group,
            choice = rows.state.choice,
            isFirst = isFirst,
            selection = if (selection.isEmpty()) null else selection.stateOf(keys),
            onSelect = { rows.toggle(keys) },
            onAcknowledge = { onEvent(ActionEvent.Start(profile, AlertAction.Acknowledge(it))) },
            onSilence = { onEvent(ActionEvent.ChooseSilence(profile, it)) },
            modifier = Modifier.itemMotion(this),
        )
    }
    itemsIndexed(
        items = group.alerts,
        key = { _, alert -> loaded.rowKey(alert) },
        contentType = { _, _ -> "alert" },
    ) { index, alert ->
        SwipeableAlertRow(
            row =
                AlertRowState(
                    alert = alert,
                    silence = alert.silencedBy.mapNotNull(loaded.silences::get).longest(),
                    shared = rows.state.choice.groupBy,
                    index = index,
                    count = group.alerts.size,
                    isRunning = rows.running.isRunning(profile, alert),
                    isStale = loaded.time.isStale,
                    isSelected = rows.isSelectedOrNull(loaded.rowKey(alert)),
                ),
            time = rows.time,
            onOpen = { rows.actions.links.onOpenAlert(profile, alert.fingerprint) },
            onSelect = { rows.toggle(setOf(loaded.rowKey(alert))) },
            onAcknowledge = { onEvent(ActionEvent.Start(profile, AlertAction.Acknowledge(listOf(alert)))) },
            onSilence = { onEvent(ActionEvent.ChooseSilence(profile, listOf(alert))) },
            modifier =
                Modifier
                    .itemMotion(this)
                    .gapAbove(index, ListItemDefaults.SegmentedGap)
                    .sharedWith(rows.shared, AlertKey(fingerprint = alert.fingerprint.value, profile = profile.value)),
        )
    }
}
