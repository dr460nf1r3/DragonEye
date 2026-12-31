package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Outcome

/**
 * The file that says which restore is not complete. It has settings and IDs, and never a login. A setting
 * can have the key of a model, so the file must be encrypted.
 */
public interface JournalFile {
    /** Null without a file. */
    public suspend fun read(): Outcome<String?>

    /** The old text stays if the write fails. */
    public suspend fun write(text: String): Outcome<Unit>

    /** Must not need free storage. */
    public suspend fun delete(): Outcome<Unit>
}
