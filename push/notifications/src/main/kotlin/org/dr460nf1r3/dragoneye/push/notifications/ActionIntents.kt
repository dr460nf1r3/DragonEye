package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.notify.SilenceAction
import java.time.Instant
import javax.inject.Inject

private const val TAG = "tag"
private const val ALERTS = "alerts"
private const val SILENCE = "silence"
private const val UNDO = "undo"

/**
 * Carries an [ActionTouch] through Android. Android compares the address of two intents and not their extras, so each
 * action of each notification has its own address.
 */
internal class ActionIntents
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        fun pending(touch: ActionTouch): PendingIntent =
            PendingIntent.getBroadcast(context, 0, intentOf(touch), FLAGS or PendingIntent.FLAG_UPDATE_CURRENT)

        /** False if the [shown] notification has other actions now, because a result or a refresh replaced it. */
        fun isOffered(
            touch: ActionTouch,
            shown: Notification,
        ): Boolean {
            val flags = FLAGS or PendingIntent.FLAG_NO_CREATE
            val pending = PendingIntent.getBroadcast(context, 0, intentOf(touch), flags)
            return shown.actions.orEmpty().any { it.actionIntent == pending }
        }

        fun button(
            touch: ActionTouch,
            needsUnlock: Boolean,
        ): NotificationCompat.Action =
            NotificationCompat.Action
                .Builder(null as IconCompat?, context.getString(touch.text.title), pending(touch))
                .setAuthenticationRequired(needsUnlock)
                .setShowsUserInterface(false)
                .build()

        private fun intentOf(touch: ActionTouch): Intent {
            val intent =
                Intent(context, NotificationActionReceiver::class.java)
                    .setData(Uri.fromParts("notification", "${touch.tag.value}/${touch.text}", null))
                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                    .putExtra(TAG, touch.tag.value)
            return when (touch) {
                is AlertTouch -> {
                    intent
                        .setAction(touch.action.name)
                        .putExtra(ALERTS, touch.alerts.map(Fingerprint::value).toTypedArray())
                        .putExtra(UNDO, touch.undo?.value)
                }

                is SilenceTouch -> {
                    intent
                        .setAction(touch.action.name)
                        .putExtra(SILENCE, touch.silence.value)
                        .putExtra(UNDO, touch.undo?.toString())
                }
            }
        }

        companion object {
            private const val FLAGS = PendingIntent.FLAG_IMMUTABLE

            /** Null if the intent does not come from [pending]. */
            fun touchOf(intent: Intent): ActionTouch? {
                val tag = intent.getStringExtra(TAG)?.let(::NotificationTag) ?: return null
                val silence = intent.getStringExtra(SILENCE)?.let(::SilenceId)
                return if (silence == null) intent.alertTouch(tag) else intent.silenceTouch(tag, silence)
            }

            private fun Intent.alertTouch(tag: NotificationTag): AlertTouch? {
                val action = NotificationAction.entries.find { it.name == this.action } ?: return null
                return AlertTouch(
                    tag = tag,
                    action = action,
                    alerts = getStringArrayExtra(ALERTS).orEmpty().mapTo(mutableSetOf(), ::Fingerprint),
                    undo = getStringExtra(UNDO)?.let(::SilenceId),
                )
            }

            private fun Intent.silenceTouch(
                tag: NotificationTag,
                silence: SilenceId,
            ): SilenceTouch? {
                val action = SilenceAction.entries.find { it.name == this.action } ?: return null
                val end = getStringExtra(UNDO)?.let(Instant::parse)
                return SilenceTouch(tag = tag, silence = silence, action = action, undo = end)
            }
        }
    }
