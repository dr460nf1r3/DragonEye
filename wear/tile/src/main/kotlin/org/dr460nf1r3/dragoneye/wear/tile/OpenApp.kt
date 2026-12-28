package org.dr460nf1r3.dragoneye.wear.tile

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.modifiers.clickable

/** Null in a test of this module, which has no app around it. */
internal fun openApp(context: Context): Clickable? =
    context.launchIntent()?.component?.let { clickable(action = launchAction(it)) }

internal fun openAppLater(context: Context): PendingIntent? =
    context.launchIntent()?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }

private fun Context.launchIntent(): Intent? = packageManager.getLaunchIntentForPackage(packageName)
