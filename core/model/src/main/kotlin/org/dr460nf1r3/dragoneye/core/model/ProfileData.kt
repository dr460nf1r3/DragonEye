package org.dr460nf1r3.dragoneye.core.model

/**
 * A store with data of a server or a user, in a file or in memory. Each one registers with `@Binds` and `@IntoSet`, and
 * an architecture test finds a store that does not.
 */
public interface ProfileData {
    /**
     * A second call for the same [end] is safe. The app calls it before and after a change that the user makes, because
     * an answer that is on its way can still be saved until then.
     */
    public suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    )
}
