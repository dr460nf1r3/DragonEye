package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** What a store has for one profile, without the state that belongs to this phone. */
public interface ProfilePart<T : Any> {
    /** The key in the file. Another name makes the content of each older file unknown. */
    public val name: String

    /** Whether a profile with this part does not need a login after a restore. */
    public val isLogin: Boolean
        get() = false

    public val format: KSerializer<T>

    /** False for what the app itself would never write for the [profile]. Anybody can write a file. */
    public fun isValid(
        profile: Profile,
        content: T,
    ): Boolean

    /** Null if the store has nothing for the [profile]. */
    public suspend fun read(profile: Profile): Outcome<T?>

    /** The [profile] is not in the `ProfileStore` yet, and its ID is new, so no other write can meet this one. */
    public suspend fun add(
        profile: Profile,
        content: T,
    ): Outcome<Unit>
}
