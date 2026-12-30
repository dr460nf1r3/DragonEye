package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.PendingEnds

/** What a restore needs from the phone, apart from the stores that have a part in a backup. */
public data class BackedPhone(
    internal val profiles: ProfileListStore,
    internal val journal: JournalFile,
    internal val relays: RelayMembership,
    internal val data: AllProfileData,
    internal val pending: PendingEnds,
)
