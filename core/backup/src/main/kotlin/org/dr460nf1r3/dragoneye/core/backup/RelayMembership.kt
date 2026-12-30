package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Profile

/** The registration of the phone at the relays, which is not in a backup. */
public interface RelayMembership {
    /** The [profiles] are still stored with their tokens. A relay that does not answer must not stop the caller. */
    public suspend fun leave(profiles: List<Profile>)

    /** Registers the stored profiles again after a restore that failed. */
    public fun renew()
}
