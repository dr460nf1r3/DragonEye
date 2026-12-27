package org.dr460nf1r3.dragoneye.push

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey

private const val OPEN = "org.dr460nf1r3.dragoneye.OPEN_NOTIFICATION"
private const val PROFILE = "profile"
private const val LABELS = "labels"
private const val SILENCES = "silences"

/** What a touch on a notification opens. The [labels] of the group are null after an error. */
internal data class NotificationTarget(
    val profile: ProfileId,
    val labels: Map<String, String>?,
    val areSilences: Boolean = false,
) {
    val screen: NavKey
        get() =
            when {
                areSilences -> SilenceListKey
                labels == null -> ProfileKey(profile.value)
                else -> AlertListKey(labels.map { (name, value) -> LabelMatcher(name = name, value = value) })
            }
}

/** Android compares the identifier and not the extras. Without it, two notifications could open the same alerts. */
internal fun NotificationTarget.toIntent(context: Context): Intent {
    val content = if (areSilences) SILENCES else labels?.toSortedMap() ?: "error"
    return Intent(context, MainActivity::class.java)
        .setAction(OPEN)
        .setIdentifier("${profile.value} $content")
        .putExtra(PROFILE, profile.value)
        .putExtra(LABELS, labels?.toBundle())
        .putExtra(SILENCES, areSilences)
}

/** Android repeats the intent that started the app when the user opens the app from the recent apps. */
internal fun Intent.notificationTarget(): NotificationTarget? {
    val isRepeated = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    val profile = if (action == OPEN && !isRepeated) getStringExtra(PROFILE) else null
    return profile?.let { id ->
        NotificationTarget(
            profile = ProfileId(id),
            labels = getBundleExtra(LABELS)?.toLabels(),
            areSilences = getBooleanExtra(SILENCES, false),
        )
    }
}

private fun Bundle.toLabels(): Map<String, String> = keySet().associateWith { getString(it).orEmpty() }

private fun Map<String, String>.toBundle() = Bundle().also { forEach(it::putString) }
