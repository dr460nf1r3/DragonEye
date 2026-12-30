package org.dr460nf1r3.dragoneye.core.backup

import java.time.Instant

/** A file that the app has read and checked, but not restored. */
public interface Backup {
    public val createdAt: Instant

    /** The version of the app that wrote the file. */
    public val appVersion: String

    public val profiles: List<Entry>

    public data class Entry(
        val name: String,
        val hasLogin: Boolean,
    )
}
