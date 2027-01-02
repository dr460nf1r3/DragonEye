package org.dr460nf1r3.dragoneye.link

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget

private const val ACTIONS = "org.dr460nf1r3.dragoneye.link"
private const val ALERTS = "$ACTIONS.ALERTS"
private const val NEW_SILENCE = "$ACTIONS.NEW_SILENCE"
private const val DASHBOARD = "$ACTIONS.DASHBOARD"
private const val PANEL = "$ACTIONS.PANEL"
private const val GROUP = "$ACTIONS.GROUP"
private const val INVESTIGATION = "$ACTIONS.INVESTIGATION"
private const val PROBLEM = "$ACTIONS.PROBLEM"
private const val SILENCES = "$ACTIONS.SILENCES"
private const val PROFILE = "$ACTIONS.profile"
private const val UID = "$ACTIONS.uid"
private const val KEY = "$ACTIONS.key"
private const val LABELS = "$ACTIONS.labels"
private const val GROUP_KEY = "$ACTIONS.group"

/** What a touch outside of the app opens. A web page can open the one of the watch too, so no link may change data. */
internal sealed interface Link {
    /** Null means the profile that is active at the time of the touch. */
    val profile: ProfileId?

    /** A widget, the tile or a shortcut. */
    data class Surface(
        val destination: SurfaceDestination,
    ) : Link {
        override val profile: ProfileId? get() = destination.profile
    }

    /** The notification of an alert group with these [labels]. */
    data class Group(
        override val profile: ProfileId,
        val labels: Map<String, String>,
    ) : Link

    /** The notification of an alert [group] with a verdict of the assistant, or while it investigates. */
    data class Investigation(
        override val profile: ProfileId,
        val group: NotificationKey,
    ) : Link

    /** "Open on phone" of the watch. */
    data class Watch(
        val target: PhoneTarget,
    ) : Link {
        override val profile: ProfileId get() = target.profile
    }

    /** The notification of a silence that ends soon. */
    data class Silences(
        override val profile: ProfileId,
    ) : Link

    /** The notification of an error, whose solution is in the profile. */
    data class Problem(
        override val profile: ProfileId,
    ) : Link
}

/** Android compares the identifier and not the extras. Without it, two notifications could open the same alerts. */
internal fun Link.toIntent(context: Context): Intent {
    val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    when (this) {
        is Link.Group -> intent.setAction(GROUP).putExtra(LABELS, labels.toBundle())
        is Link.Investigation -> intent.setAction(INVESTIGATION).putExtra(GROUP_KEY, group.value)
        is Link.Problem -> intent.action = PROBLEM
        is Link.Silences -> intent.action = SILENCES
        is Link.Surface -> intent.describe(destination)
        is Link.Watch -> intent.setAction(Intent.ACTION_VIEW).data = target.toUri().toUri()
    }
    return intent.setIdentifier(toString()).putExtra(PROFILE, profile?.value)
}

private fun Intent.describe(destination: SurfaceDestination) {
    when (destination) {
        is SurfaceDestination.Alerts -> {
            action = ALERTS
        }

        SurfaceDestination.NewSilence -> {
            action = NEW_SILENCE
        }

        is SurfaceDestination.Dashboard -> {
            setAction(DASHBOARD).putExtra(UID, destination.uid)
        }

        is SurfaceDestination.PanelPage -> {
            setAction(PANEL)
                .putExtra(UID, destination.uid)
                .putExtra(KEY, destination.panel.value)
        }
    }
}

/**
 * The link of this intent, or null for another intent.
 *
 * Android repeats the intent that started the app when the user opens the app from the recent apps. The user then
 * expects the last screen and not the one of the link.
 */
internal fun Intent.link(): Link? {
    val profile = getStringExtra(PROFILE)?.let(::ProfileId)
    return when {
        flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0 -> null
        action == Intent.ACTION_VIEW -> dataString?.let(PhoneTarget::parse)?.let(Link::Watch)
        action == ALERTS -> Link.Surface(SurfaceDestination.Alerts(profile))
        action == NEW_SILENCE -> Link.Surface(SurfaceDestination.NewSilence)
        profile == null -> null
        else -> linkIn(profile)
    }
}

/** The text that another app shares, or null for another intent. Any app can send it, so it must not change data. */
internal fun Intent.sharedText(): String? =
    if (action == Intent.ACTION_SEND && flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
        getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
    } else {
        null
    }

private fun Intent.linkIn(profile: ProfileId): Link? =
    when (action) {
        DASHBOARD -> getStringExtra(UID)?.let { Link.Surface(SurfaceDestination.Dashboard(profile, uid = it)) }
        PANEL -> panelIn(profile)
        GROUP -> getBundleExtra(LABELS)?.let { Link.Group(profile, it.toLabels()) }
        INVESTIGATION -> getStringExtra(GROUP_KEY)?.let { Link.Investigation(profile, NotificationKey(it)) }
        PROBLEM -> Link.Problem(profile)
        SILENCES -> Link.Silences(profile)
        else -> null
    }

private fun Intent.panelIn(profile: ProfileId): Link? {
    val uid = getStringExtra(UID)
    val panel = getStringExtra(KEY)?.let(::PanelKey)
    return if (uid == null || panel == null) null else Link.Surface(SurfaceDestination.PanelPage(profile, uid, panel))
}

private fun Bundle.toLabels(): Map<String, String> = keySet().associateWith { getString(it).orEmpty() }

private fun Map<String, String>.toBundle() = Bundle().also { forEach(it::putString) }
