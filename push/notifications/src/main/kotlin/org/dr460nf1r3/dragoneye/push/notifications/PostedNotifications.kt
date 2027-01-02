package org.dr460nf1r3.dragoneye.push.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

private const val ID = 1
private const val LONGEST_CHANGE_MILLISECONDS = 2_000L
private val PAUSE = 50.milliseconds

/** The notifications of this module that Android shows now, with a summary for each profile that has one. */
@Singleton
internal class PostedNotifications
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val group: ProfileGroup,
    ) {
        private val manager = NotificationManagerCompat.from(context)

        // Android does a change after the call for it, so its answer can be older than these.
        private val changes = mutableMapOf<NotificationTag, Change>()

        private val active: Map<NotificationTag, Notification>
            get() =
                manager.activeNotifications
                    .filter { it.id == ID && it.tag != null }
                    .associate { NotificationTag(it.tag) to it.notification }

        /** Without the summaries. */
        val all: Map<NotificationTag, Notification>
            get() = active.filterKeys { !it.isSummary }

        private val Notification.isBlocked: Boolean
            get() = manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE

        fun canPost(): Boolean = manager.areNotificationsEnabled()

        /**
         * Without the permission this has no effect, because the user can take it away at any time. The same applies to
         * a channel that the user turned off.
         */
        @Synchronized
        fun post(
            tag: NotificationTag,
            notification: Notification,
        ) {
            change(tag, notification)
            updateSummary(tag.profile)
        }

        @Synchronized
        fun cancel(tag: NotificationTag) {
            change(tag, null)
            updateSummary(tag.profile)
        }

        /**
         * Makes the [change] of a notification that is there, unless it is null. The answer of Android can be older
         * than the post. A notification that the user removed is not there either, so it waits until this is certain.
         */
        suspend fun update(
            tag: NotificationTag,
            change: (Notification) -> Notification?,
        ) {
            withTimeoutOrNull(LONGEST_CHANGE_MILLISECONDS.milliseconds) { while (isLate(tag)) delay(PAUSE) }
            updateNow(tag, change)
        }

        /** What the app showed last, also if Android still answers with the one before it. Null if it is not there. */
        @Synchronized
        fun latest(tag: NotificationTag): Notification? {
            forgetOldChanges()
            val shown = active[tag]
            val change = changes[tag]
            return if (shown == null || change == null) shown else change.notification
        }

        @Synchronized
        private fun updateNow(
            tag: NotificationTag,
            change: (Notification) -> Notification?,
        ) {
            latest(tag)?.let(change)?.let { post(tag, it) }
        }

        @Synchronized
        private fun isLate(tag: NotificationTag): Boolean {
            forgetOldChanges()
            return changes[tag]?.notification != null && tag !in active
        }

        /** Call it after each change. Android removes all notifications of the group together with their summary. */
        @Synchronized
        fun updateSummary(profile: ProfileId) {
            val (summaries, cards) = expectedOf(profile).entries.partition { it.key.isSummary }
            val shown = summaries.singleOrNull()?.value
            val wanted = if (cards.isEmpty()) null else group.summaryOf(profile, cards.map { it.value })
            val isSame = if (shown == null || wanted == null) shown == wanted else ProfileGroup.isSame(shown, wanted)
            if (!isSame) change(NotificationTag.forSummary(profile), wanted)
        }

        private fun change(
            tag: NotificationTag,
            notification: Notification?,
        ) {
            if (notification == null) {
                manager.cancel(tag.value, ID)
            } else {
                val permission = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                if (permission != PackageManager.PERMISSION_GRANTED || notification.isBlocked) return
                manager.notify(tag.value, ID, notification)
            }
            changes[tag] = Change(notification, SystemClock.elapsedRealtime())
        }

        private fun expectedOf(profile: ProfileId): Map<NotificationTag, Notification> {
            forgetOldChanges()
            return buildMap {
                putAll(active)
                changes.forEach { (tag, change) ->
                    if (change.notification == null) remove(tag) else put(tag, change.notification)
                }
            }.filterKeys { it.profile == profile }
        }

        private fun forgetOldChanges() {
            val now = SystemClock.elapsedRealtime()
            changes.values.removeIf { now - it.time > LONGEST_CHANGE_MILLISECONDS }
        }

        private data class Change(
            /** Null after a removal. */
            val notification: Notification?,
            val time: Long,
        )
    }
