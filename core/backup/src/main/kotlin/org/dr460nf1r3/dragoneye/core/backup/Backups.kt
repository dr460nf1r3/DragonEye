package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Writes the state of the app to a file, and replaces the state with the one of a file. */
public interface Backups {
    /** Gives the bytes of the file. Without a [password], anybody can read the logins in it. */
    public suspend fun create(password: String?): Outcome<ByteArray>

    /** Changes nothing. The [password] is only used if the [file] is encrypted. */
    public suspend fun open(
        file: ByteArray,
        password: String?,
    ): OpenedBackup

    /** Replaces all profiles and settings. After a failure the old ones are still there. */
    public suspend fun restore(backup: Backup): Outcome<Unit>
}
