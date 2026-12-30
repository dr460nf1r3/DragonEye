package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The profiles of the phone as a whole. */
public interface ProfileListStore {
    /** Without a profile whose deletion is pending, because the user deleted it. */
    public suspend fun read(): Outcome<ProfileList>

    /** Replaces the profiles, the active one and the mark of the [restore] in one write. */
    public suspend fun replace(
        next: ProfileList,
        restore: String,
    ): Outcome<Unit>

    /** The mark of the last [replace]. A later change of a profile keeps it. */
    public suspend fun lastRestore(): Outcome<String?>
}
