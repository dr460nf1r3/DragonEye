package org.dr460nf1r3.dragoneye.core.backup

import java.time.Clock

/** What a new backup or a restored profile gets that is not from a store. */
public data class BackupStamp(
    internal val appVersion: String,
    internal val clock: Clock,
    /** Two results must never be equal. */
    internal val newId: () -> String,
)
