package org.dr460nf1r3.dragoneye.feature.settings.backup

/** The files of the phone by their address. The picker of Android makes an empty one before the app writes to it. */
internal class FakeBackupFiles : BackupFiles {
    val files = mutableMapOf<String, ByteArray>()
    var isFull = false
    var isDeletable = true
    var isTooLarge = false

    /** What happens on the phone while the app writes. */
    var beforeWrite: suspend () -> Unit = {}

    override suspend fun read(address: String): FileContent =
        if (isTooLarge) {
            FileContent.TooLarge
        } else {
            files[address]?.let(FileContent::Bytes) ?: FileContent.NotReadable
        }

    override suspend fun write(
        address: String,
        content: ByteArray,
    ): Boolean {
        beforeWrite()
        files[address] = if (isFull) content.copyOf(1) else content
        return !isFull
    }

    override suspend fun delete(address: String): Boolean {
        if (isDeletable) files -= address
        return isDeletable
    }
}
