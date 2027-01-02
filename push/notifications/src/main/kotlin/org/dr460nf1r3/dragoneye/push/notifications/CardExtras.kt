package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.os.Bundle
import androidx.core.app.NotificationCompat

private const val ORIGINAL = "org.dr460nf1r3.dragoneye.original"
private const val TEMPORARY = "org.dr460nf1r3.dragoneye.temporary"
private const val ALERT = "org.dr460nf1r3.dragoneye.alert"

/** True for the result of an action. A refresh must not take it or its undo away. */
internal val Notification.isTemporary: Boolean
    get() = extras.getBoolean(TEMPORARY)

/** The notification before the first action, so that a second result does not contain the first one. */
internal val Notification.original: Notification
    get() = extras.getParcelable(ORIGINAL, Notification::class.java) ?: this

/** Null if it is not the notification of an alert group. */
internal val Notification.alertCard: AlertCard?
    get() = extras.getBundle(ALERT)?.let(AlertCard::fromBundle)

internal val Notification.subText: String?
    get() = extras.getCharSequence(NotificationCompat.EXTRA_SUB_TEXT)?.toString()

internal val Notification.isAutoCancel: Boolean
    get() = flags and Notification.FLAG_AUTO_CANCEL != 0

internal val Notification.buttons: List<NotificationCompat.Action>
    get() = List(NotificationCompat.getActionCount(this)) { NotificationCompat.getAction(this, it) }.filterNotNull()

internal fun NotificationCompat.Builder.markTemporary(): NotificationCompat.Builder =
    addExtras(Bundle().apply { putBoolean(TEMPORARY, true) })

internal fun NotificationCompat.Builder.keepOriginal(original: Notification): NotificationCompat.Builder =
    addExtras(Bundle().apply { putParcelable(ORIGINAL, original) })

internal fun NotificationCompat.Builder.keepAlert(alert: AlertCard): NotificationCompat.Builder =
    addExtras(Bundle().apply { putBundle(ALERT, alert.toBundle()) })
