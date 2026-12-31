package org.dr460nf1r3.dragoneye.core.model

/** The files that the user gives to other apps. They are only there for a short time. */
public interface SharedFiles {
    /**
     * Writes the [file] with data of the [profile], and gives the address that another app can read after a grant. It
     * fails after the end of the session, because the data can then belong to somebody else.
     */
    public suspend fun save(
        profile: Profile,
        file: SharedFile,
    ): Outcome<String>
}
