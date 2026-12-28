package org.dr460nf1r3.dragoneye.update

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateDisplay
import javax.inject.Inject
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val CHANNEL = "app-updates"
private const val TAG = "app-update"
private const val ID = 0

/** Says nothing about a stack, so the lock screen can show it. */
internal class UpdateNotification
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val releases: ReleaseSource,
    ) : UpdateDisplay {
        private val manager = NotificationManagerCompat.from(context)

        override fun open() {
            manager.createNotificationChannel(
                NotificationChannelCompat
                    .Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.update_channel))
                    .build(),
            )
        }

        override fun announce(version: ReleaseVersion) {
            val permission = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            if (permission != PackageManager.PERMISSION_GRANTED) return
            open()
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL)
                    .setSmallIcon(Icons.drawable.ui_eye)
                    .setContentTitle(context.getString(R.string.update_available, version))
                    .setContentText(context.getString(R.string.update_open))
                    .setContentIntent(pageOf(version))
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
            manager.notify(TAG, ID, notification)
        }

        override fun withdraw() {
            manager.cancel(TAG, ID)
        }

        /** Android removes the notifications of a channel together with it. */
        override fun close() {
            manager.deleteNotificationChannel(CHANNEL)
        }

        private fun pageOf(version: ReleaseVersion): PendingIntent =
            PendingIntent.getActivity(
                context,
                ID,
                Intent(Intent.ACTION_VIEW, releases.pageOf(version).toUri()),
                PendingIntent.FLAG_IMMUTABLE,
            )
    }
