package org.dr460nf1r3.dragoneye.push.notifications

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationChannelGroupCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

/** The channels in the system settings, with a group for each profile. */
class NotificationChannels
    @Inject
    internal constructor(
        @param:ApplicationContext private val context: Context,
        private val posted: PostedNotifications,
    ) {
        private val manager = NotificationManagerCompat.from(context)

        /** Call it for each change of the profiles. A deleted profile also loses its notifications. */
        fun replaceProfiles(profiles: List<Profile>) {
            profiles.forEach(::add)
            val known = profiles.map { it.id.value }
            posted.all.keys
                .filter { it.profile.value !in known }
                .forEach(posted::cancel)
            manager.notificationChannelGroupsCompat
                .map { it.id }
                .filter { it !in known }
                .forEach(manager::deleteNotificationChannelGroup)
        }

        /** Android keeps what the user changed in a channel that exists, and only takes a new name. */
        internal fun add(profile: Profile) {
            val group = profile.id.value
            manager.createNotificationChannelGroup(
                NotificationChannelGroupCompat.Builder(group).setName(profile.name).build(),
            )
            val channels =
                AlertChannel.entries.map { channel ->
                    NotificationChannelCompat
                        .Builder(channel.idFor(profile.id), channel.importance)
                        .setName(context.getString(channel.title))
                        .setGroup(group)
                        .build()
                }
            manager.createNotificationChannelsCompat(channels)
        }
    }
