package org.dr460nf1r3.dragoneye.core.backup

public sealed interface OpenedBackup {
    public data class Ready(
        val backup: Backup,
    ) : OpenedBackup

    public data object PasswordNeeded : OpenedBackup

    /** The password is wrong, or somebody changed the encrypted file. Nobody can tell which one it is. */
    public data object NotDecrypted : OpenedBackup

    /** The file is damaged, or it is no backup of this app. */
    public data object Unreadable : OpenedBackup

    /** A newer version of the app wrote the file. */
    public data object TooNew : OpenedBackup
}
