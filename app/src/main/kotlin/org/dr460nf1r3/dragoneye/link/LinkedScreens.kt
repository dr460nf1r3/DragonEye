package org.dr460nf1r3.dragoneye.link

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.links.SharedLink
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.InvestigationKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey

/** The [screens] of a link, the visible one last. */
internal data class LinkedScreens(
    /** The screens open when they belong to this profile. Null is for the ones that need no profile. */
    val profile: ProfileId?,
    val screens: List<NavKey>,
    /** True keeps the open screens below, because a notification can come while the user types there. */
    val isAbove: Boolean,
)

internal fun Link.toScreens(profile: ProfileId): LinkedScreens =
    when (this) {
        is Link.Group -> {
            above(
                profile,
                AlertListKey(labels.map { (name, value) -> LabelMatcher(name = name, value = value) }),
            )
        }

        is Link.Investigation -> {
            above(profile, InvestigationKey(group.value))
        }

        is Link.Problem -> {
            above(profile, ProfileKey(profile.value))
        }

        is Link.Silences -> {
            above(profile, SilenceListKey)
        }

        is Link.Watch -> {
            LinkedScreens(profile, target.screens(), isAbove = true)
        }

        is Link.Surface -> {
            LinkedScreens(profile, destination.screens(), isAbove = false)
        }
    }

/** A panel has its dashboard below it. The link is for the visible screen, and the other one takes over its choices. */
internal fun SharedLink.ToDashboard.toScreens(profile: ProfileId): LinkedScreens {
    val uid = dashboard.uid
    val start = dashboard.start
    val screens =
        panel?.let { listOf(DashboardKey(uid), FullScreenPanelKey(uid = uid, panel = it.value, start = start)) }
            ?: listOf(DashboardKey(uid, start))
    return LinkedScreens(profile, screens, isAbove = true)
}

private fun above(
    profile: ProfileId,
    screen: NavKey,
) = LinkedScreens(profile, listOf(screen), isAbove = true)

private fun PhoneTarget.screens(): List<NavKey> = listOfNotNull(AlertListKey(), alert?.let { AlertKey(it.value) })

private fun SurfaceDestination.screens(): List<NavKey> =
    when (this) {
        is SurfaceDestination.Alerts -> {
            listOf(AlertListKey())
        }

        is SurfaceDestination.Dashboard -> {
            listOf(DashboardListKey, DashboardKey(uid))
        }

        is SurfaceDestination.PanelPage -> {
            listOf(DashboardListKey, DashboardKey(uid), FullScreenPanelKey(uid, panel.value))
        }

        SurfaceDestination.NewSilence -> {
            listOf(AlertListKey(), SilenceFormKey())
        }
    }
