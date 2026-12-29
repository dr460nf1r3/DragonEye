package org.dr460nf1r3.dragoneye.core.model

/**
 * A store with data of a server or a user, in a file or in memory. Each one registers with `@Binds` and `@IntoSet`, and
 * an architecture test finds a store that does not.
 */
public interface ProfileData {
    /**
     * The app calls it after the change that the user made, and again if a store failed or the process ended. A failure
     * says that data is left, so a deletion must not need anything but the file, for example no key.
     */
    public suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit>
}
