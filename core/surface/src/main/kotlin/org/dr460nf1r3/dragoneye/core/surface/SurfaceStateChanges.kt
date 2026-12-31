package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading

/** A widget with another choice forgets its value, because that belongs to the old one. */
public fun SurfaceState.choose(
    widget: Int,
    choice: WidgetChoice,
): SurfaceState = if (widgets[widget] == choice) this else remove(widget).copy(widgets = widgets + (widget to choice))

public fun SurfaceState.remove(widget: Int): SurfaceState =
    copy(widgets = widgets - widget).withPanelsOf { it != widget }

private fun SurfaceState.withPanelsOf(isKept: (Int) -> Boolean): SurfaceState =
    copy(stats = stats.filterKeys(isKept), charts = charts.filterKeys(isKept))

/**
 * The widgets of a deleted profile stay on the home screen, so they stay here too and can say what happened. The values
 * of their variables can be names of hosts or tenants and do not stay.
 */
internal fun SurfaceState.forget(profile: ProfileId): SurfaceState =
    copy(
        widgets =
            widgets.mapValues { (_, choice) ->
                if (choice.profile == profile) choice.withoutValues() else choice
            },
        alerts = alerts - profile,
    ).withPanelsOf { widgets[it]?.profile != profile }

/** Whether somebody can see the alerts of the [profile]. The tile always shows the [active] one. */
internal fun SurfaceState.needsAlertsOf(
    profile: ProfileId,
    active: ProfileId?,
): Boolean {
    val isInTile = hasTile && profile == active
    return hasWatch || isInTile || widgets.values.any { it is WidgetChoice.Alerts && it.profile == profile }
}

/**
 * The surfaces of the [profile] say that it has no login, and have no value of the user before. A widget with values
 * for its variables loses its whole choice, because it would show other values after the next login without a word.
 */
internal fun SurfaceState.signOut(profile: ProfileId): SurfaceState {
    val left = widgets.filterValues { it.profile != profile || it.withoutValues() == it }
    return copy(widgets = left).withPanelsOf(left::containsKey).withoutReadings(profile)
}

private fun SurfaceState.withoutReadings(profile: ProfileId): SurfaceState {
    val end = Reading<Nothing>(last = null, problem = ReadProblem.SIGNED_OUT)
    return copy(
        alerts = alerts.mapValues { (owner, reading) -> if (owner == profile) end else reading },
        stats = stats.mapValues { (widget, reading) -> if (widgets[widget]?.profile == profile) end else reading },
        charts = charts.mapValues { (widget, reading) -> if (widgets[widget]?.profile == profile) end else reading },
    )
}

/** The file is not encrypted, so it must not keep a value of a user who left, also after an expired login. */
public fun SurfaceState.after(
    profile: ProfileId,
    end: ProfileEnd,
): SurfaceState =
    when (end) {
        ProfileEnd.SIGNED_OUT -> signOut(profile)
        ProfileEnd.SESSION_ENDED -> withoutReadings(profile)
        ProfileEnd.DELETED, ProfileEnd.MOVED -> forget(profile)
    }

private fun WidgetChoice.withoutValues(): WidgetChoice =
    when (this) {
        is WidgetChoice.Alerts -> this
        is WidgetChoice.Chart -> copy(selection = VariableSelection())
        is WidgetChoice.Stat -> copy(selection = VariableSelection())
    }
