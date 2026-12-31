package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Whose alerts the alert list shows. The choice belongs to the phone and to no profile. */
public interface AlertListSettings {
    /** True if the user chose to see the alerts of all profiles. */
    public val hasAllProfiles: Flow<Boolean>

    public suspend fun setAllProfiles(hasAll: Boolean): Outcome<Unit>
}

/** All profiles while the alert list shows them together, or null. One profile is never together with another. */
public fun AlertListSettings.togetherIn(profiles: Flow<List<Profile>>): Flow<List<Profile>?> =
    combine(profiles, hasAllProfiles) { all, isChosen -> all.takeIf { isChosen && all.size > 1 } }
        .distinctUntilChanged()
