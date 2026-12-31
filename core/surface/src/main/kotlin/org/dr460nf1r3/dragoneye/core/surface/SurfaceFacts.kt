package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.Reading
import java.time.Instant

/**
 * What the app knows when it draws a surface. The counts of the alerts are visible in each case, because a number does
 * not say what is broken. The app lock and the lock screen hide the names, and the app lock also hides a panel.
 */
internal class SurfaceFacts(
    private val state: SurfaceState,
    private val profiles: List<Profile>,
    private val active: Profile?,
    private val isAppLocked: Boolean,
) {
    fun alerts(
        widget: Int,
        place: WidgetPlace,
        now: Instant,
    ): SurfaceScene<AlertCounts> =
        chosen<WidgetChoice.Alerts, AlertCounts>(widget) { _, profile ->
            countsOf(profile, now, isNamed = !isAppLocked && place == WidgetPlace.HOME_SCREEN)
        }

    fun stat(
        widget: Int,
        now: Instant,
    ): SurfaceScene<StatValues> =
        chosen<WidgetChoice.Stat, StatValues>(widget) { choice, profile ->
            SurfaceDestination.Dashboard(profile.id, choice.dashboard).with(profile, state.stats[widget], now)
        }

    fun chart(
        widget: Int,
        now: Instant,
    ): SurfaceScene<StoredChart> =
        chosen<WidgetChoice.Chart, StoredChart>(widget) { choice, profile ->
            SurfaceDestination
                .PanelPage(profile.id, choice.dashboard, choice.panel)
                .with(profile, state.charts[widget], now)
        }

    private fun <T> SurfaceDestination.with(
        profile: Profile,
        reading: Reading<T>?,
        now: Instant,
    ): SurfaceScene<T> =
        if (isAppLocked) {
            SurfaceScene(null, SurfaceContent.Missing(SurfaceContent.Reason.LOCKED), this)
        } else {
            SurfaceScene(profile.name, reading.contentAt(now), this)
        }

    /** The tile never has a name, because Android shows it on the lock screen too. */
    fun tile(now: Instant): SurfaceScene<AlertCounts> =
        active?.let { countsOf(it, now, isNamed = false) } ?: empty(SurfaceContent.Reason.NO_PROFILE)

    private inline fun <reified C : WidgetChoice, T> chosen(
        widget: Int,
        draw: (C, Profile) -> SurfaceScene<T>,
    ): SurfaceScene<T> {
        val choice = state.widgets[widget] as? C ?: return empty(SurfaceContent.Reason.NOT_CHOSEN)
        val profile = profiles.find { it.id == choice.profile }
        return if (profile == null) empty(SurfaceContent.Reason.NO_PROFILE) else draw(choice, profile)
    }

    private fun countsOf(
        profile: Profile,
        now: Instant,
        isNamed: Boolean,
    ): SurfaceScene<AlertCounts> =
        SurfaceScene(
            profile = profile.name.takeIf { isNamed },
            content =
                if (profile.alertmanagerUid == null) {
                    SurfaceContent.Missing(SurfaceContent.Reason.NO_ALERTMANAGER)
                } else {
                    state.alerts[profile.id].contentAt(now)
                },
            destination = SurfaceDestination.Alerts(profile.id),
        )

    private fun empty(reason: SurfaceContent.Reason) = SurfaceScene(null, SurfaceContent.Missing(reason), null)
}
