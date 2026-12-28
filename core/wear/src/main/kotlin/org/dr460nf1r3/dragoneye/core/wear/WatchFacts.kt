package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading

private const val PROFILE_NAME_LENGTH = 60

/** The settings of the phone that decide what the watch may know. */
internal data class WatchFacts(
    val profiles: List<Profile>,
    val active: ProfileId?,
    val isAppLocked: Boolean,
)

/** The app lock hides each name, as on the widgets. A number does not say what is broken. */
internal fun WatchFacts.describe(
    profile: Profile,
    reading: Reading<WatchContent>,
): WatchAlerts =
    WatchAlerts(
        profile = profile.id,
        name = profile.name.takeUnless { isAppLocked }?.cutTo(PROFILE_NAME_LENGTH),
        isActive = profile.id == active,
        reading = if (isAppLocked) reading.withoutDetails() else reading,
        isAppLocked = isAppLocked,
    )

private fun Reading<WatchContent>.withoutDetails() =
    copy(last = last?.let { it.copy(value = it.value.copy(details = null)) })
