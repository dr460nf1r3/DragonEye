package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.state.ToggleableState
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertsOf
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.rowKey
import org.dr460nf1r3.dragoneye.feature.alerts.rowPrefix

/** The keys of the rows that the list shows. */
internal val AlertListState.Content.rowKeys: Set<String>
    get() = parts.flatMapTo(mutableSetOf(), AlertPart::rowKeys)

private val AlertPart.rowKeys: List<String>
    get() = groups.flatMap { it.alerts }.map { profile.id.rowKey(it.fingerprint) }

internal val AlertListState.Content.selected: List<AlertsOf> get() = parts.mapNotNull { it.selected(selection) }

private fun AlertPart.selected(rows: Set<String>): AlertsOf? {
    val alerts = groups.flatMap { it.alerts }.filter { profile.id.rowKey(it.fingerprint) in rows }
    return if (alerts.isEmpty()) null else AlertsOf(profile.id, alerts)
}

/** A silenced alert needs no acknowledgement. */
internal val List<AlertsOf>.open: List<AlertsOf>
    get() =
        mapNotNull { (profile, alerts) ->
            val open = alerts.filter { it.state != AlertState.SILENCED }
            if (open.isEmpty()) null else AlertsOf(profile, open)
        }

internal fun List<AlertsOf>.isRunning(state: ActionState): Boolean =
    any { (profile, alerts) -> alerts.any { state.isRunning(profile, it) } }

/**
 * The rows that stay selected in the list [content]. An alert that ended or that a filter hides leaves the selection,
 * but the alerts of a profile without an answer keep their place.
 */
internal fun Set<String>.keptIn(content: AlertListState.Content): Set<String> {
    val shown = content.rowKeys
    val unknown = content.parts.filter { it.state !is AlertFeed.State.Loaded }.map { it.profile.id.rowPrefix }
    return filterTo(mutableSetOf()) { key -> key in shown || unknown.any(key::startsWith) }
}

/** What the heading of a group with these [rows] shows and changes. */
internal fun Set<String>.stateOf(rows: Set<String>): ToggleableState =
    when {
        containsAll(rows) -> ToggleableState.On
        rows.any(::contains) -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }

/** Adds all [rows], or removes them if all of them are selected. */
internal fun Set<String>.toggled(rows: Set<String>): Set<String> = if (containsAll(rows)) this - rows else this + rows
