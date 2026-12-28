package org.dr460nf1r3.dragoneye.link

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey

/** The [screens] of a link, the visible one last. */
internal data class LinkedScreens(
    val screens: List<NavKey>,
    /** True keeps the open screens below, because a notification can come while the user types there. */
    val isAbove: Boolean,
)

internal fun Link.toScreens(): LinkedScreens =
    when (this) {
        is Link.Group -> above(AlertListKey(labels.map { (name, value) -> LabelMatcher(name = name, value = value) }))
        is Link.Problem -> above(ProfileKey(profile.value))
        is Link.Silences -> above(SilenceListKey)
        is Link.Watch -> above(target.screens())
        is Link.Surface -> LinkedScreens(destination.screens(), isAbove = false)
    }

private fun above(screen: NavKey) = above(listOf(screen))

private fun above(screens: List<NavKey>) = LinkedScreens(screens, isAbove = true)

private fun PhoneTarget.screens(): List<NavKey> = listOfNotNull(AlertListKey(), alert?.let { AlertKey(it.value) })

private fun SurfaceDestination.screens(): List<NavKey> =
    when (this) {
        is SurfaceDestination.Alerts -> listOf(AlertListKey())
        is SurfaceDestination.Dashboard -> listOf(DashboardListKey, DashboardKey(uid))
        SurfaceDestination.NewSilence -> listOf(AlertListKey(), SilenceFormKey())
    }
