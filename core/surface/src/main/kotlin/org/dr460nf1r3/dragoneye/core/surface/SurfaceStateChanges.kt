package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A widget with another choice forgets its value, because that belongs to the old one. */
public fun SurfaceState.choose(
    widget: Int,
    choice: WidgetChoice,
): SurfaceState =
    if (widgets[widget] == choice) this else copy(widgets = widgets + (widget to choice), stats = stats - widget)

public fun SurfaceState.remove(widget: Int): SurfaceState = copy(widgets = widgets - widget, stats = stats - widget)

/** The widgets of a deleted profile stay on the home screen, so they stay here too and can say what happened. */
public fun SurfaceState.forget(profile: ProfileId): SurfaceState =
    copy(alerts = alerts - profile, stats = stats.filterKeys { widgets[it]?.profile != profile })

/** Whether somebody can see the alerts of the [profile]. The tile always shows the [active] one. */
internal fun SurfaceState.needsAlertsOf(
    profile: ProfileId,
    active: ProfileId?,
): Boolean {
    val isInTile = hasTile && profile == active
    return hasWatch || isInTile || widgets.values.any { it is WidgetChoice.Alerts && it.profile == profile }
}

internal fun SurfaceState.statWidgets(): Map<WidgetChoice.Stat, List<Int>> =
    widgets.entries
        .mapNotNull { (widget, choice) -> (choice as? WidgetChoice.Stat)?.let { it to widget } }
        .groupBy({ it.first }, { it.second })
