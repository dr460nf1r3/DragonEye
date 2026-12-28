package org.dr460nf1r3.dragoneye.core.model

import java.io.IOException

/** The one place that tells all stores of a profile that its user can be another one. */
public class AllProfileData(
    /** A function, because a store can need the profiles, and a change of a profile needs the stores. */
    private val stores: () -> Set<ProfileData>,
) {
    /** A store that fails does not keep the data of the other ones. The first failure then goes to the caller. */
    public suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        val failures =
            stores().mapNotNull { store ->
                try {
                    store.forget(profile, end)
                    null
                } catch (exception: IOException) {
                    exception
                }
            }
        failures.firstOrNull()?.let { throw it }
    }
}
