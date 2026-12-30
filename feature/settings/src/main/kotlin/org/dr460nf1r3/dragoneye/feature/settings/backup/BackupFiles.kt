package org.dr460nf1r3.dragoneye.feature.settings.backup

/** The files that the user chooses. The address is the text of the `Uri` that the picker of Android gives. */
interface BackupFiles {
    suspend fun read(address: String): FileContent

    /** Replaces the content. After a false, an incomplete file can be left. */
    suspend fun write(
        address: String,
        content: ByteArray,
    ): Boolean

    /** False if the file is still there. */
    suspend fun delete(address: String): Boolean
}
