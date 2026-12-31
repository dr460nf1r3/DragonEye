package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * All profiles for one screen that shows them together, which each view model has for itself. It is the [OwnProfile] of
 * such a screen: what the screen knows about a profile belongs to one user of one Grafana.
 */
public interface OwnProfiles {
    /**
     * The profiles in the order of the settings, or null while the screen shows only the active one. A profile is
     * missing for good when another Grafana URL or another user follows. The end of its session changes nothing here.
     */
    public val together: Flow<List<Profile>?>
}

/** False if the screen must not write to the [profile] any more. */
public suspend fun OwnProfiles.has(profile: ProfileId): Boolean = together.first().orEmpty().any { it.id == profile }
