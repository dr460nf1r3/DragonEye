package org.dr460nf1r3.dragoneye.link

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.push.notifications.NotificationLinks
import org.dr460nf1r3.dragoneye.surface.SurfaceLinks
import javax.inject.Inject

/** Leads from the notifications and the surfaces to the only activity, which has the app lock. */
internal class ActivityLinks
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : NotificationLinks,
        SurfaceLinks {
        override fun open(
            profile: ProfileId,
            labels: Map<String, String>?,
        ): PendingIntent =
            pending(if (labels == null) Link.Problem(profile) else Link.Group(profile, labels.toSortedMap()))

        override fun openInvestigation(
            profile: ProfileId,
            group: NotificationKey,
        ): PendingIntent = pending(Link.Investigation(profile, group))

        override fun openSilences(profile: ProfileId): PendingIntent = pending(Link.Silences(profile))

        override fun open(destination: SurfaceDestination?): Intent =
            destination?.let { Link.Surface(it).toIntent(context) }
                ?: checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))

        private fun pending(link: Link): PendingIntent =
            PendingIntent.getActivity(context, 0, link.toIntent(context), PendingIntent.FLAG_IMMUTABLE)
    }
