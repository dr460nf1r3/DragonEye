package org.dr460nf1r3.dragoneye.surface

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import javax.inject.Inject

private const val ACTIONS = "org.dr460nf1r3.dragoneye.surface"
private const val ALERTS = "$ACTIONS.ALERTS"
private const val NEW_SILENCE = "$ACTIONS.NEW_SILENCE"
private const val DASHBOARD = "$ACTIONS.DASHBOARD"
private const val PROFILE = "$ACTIONS.profile"
private const val UID = "$ACTIONS.uid"

/** The intents that open the app at a screen. The app lock covers that screen as each other one. */
class SurfaceIntents
    @Inject
    internal constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Without a [destination] it opens the app as its icon does. */
        internal fun open(destination: SurfaceDestination?): Intent {
            val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            return when (destination) {
                null -> {
                    intent
                }

                is SurfaceDestination.Alerts -> {
                    intent.setAction(ALERTS).putExtra(PROFILE, destination.profile?.value)
                }

                SurfaceDestination.NewSilence -> {
                    intent.setAction(NEW_SILENCE)
                }

                is SurfaceDestination.Dashboard -> {
                    intent
                        .setAction(DASHBOARD)
                        .putExtra(PROFILE, destination.profile.value)
                        .putExtra(UID, destination.uid)
                }
            }
        }

        internal fun pending(destination: SurfaceDestination?): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                open(destination),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }

/**
 * The screen that a widget, the tile or a shortcut wants to open, or null for another intent.
 *
 * Android repeats the intent that started the app when the user opens the app from the recent apps. The user then
 * expects the last screen and not the one of the widget.
 */
fun Intent.surfaceDestination(): SurfaceDestination? {
    val profile = getStringExtra(PROFILE)?.let(::ProfileId)
    val uid = getStringExtra(UID)
    return when {
        flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0 -> null
        action == ALERTS -> SurfaceDestination.Alerts(profile)
        action == NEW_SILENCE -> SurfaceDestination.NewSilence
        action == DASHBOARD && profile != null && uid != null -> SurfaceDestination.Dashboard(profile, uid)
        else -> null
    }
}
