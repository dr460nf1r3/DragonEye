package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * The last values of the servers, encrypted. An entry belongs to the user and the Grafana of its profile. Another user
 * and a profile without a session get nothing.
 *
 * A value that the phone cannot save or read counts as missing, and the log has the reason. Only a deletion of all
 * entries can fail, because the data is then still there.
 */
public interface KeptStore {
    /** Whose entries the [profile] has now, or null if nobody can read or write one. */
    public suspend fun ownerOf(profile: Profile): String?

    public suspend fun <T> read(
        profile: Profile,
        kind: KeptKind<T>,
        id: String,
    ): Dated<T>?

    /** Does nothing if the [profile] has another Grafana now, because the answer is then from the old one. */
    public suspend fun <T> write(
        profile: Profile,
        entry: KeptEntry<T>,
    )

    /** The entries of one [kind], in no order. */
    public suspend fun headers(
        profile: Profile,
        kind: KeptKind<*>,
    ): List<KeptHeader>

    public suspend fun delete(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    )

    public suspend fun deleteAll(profile: ProfileId): Outcome<Unit>

    /** The entries of all profiles. */
    public suspend fun deleteAll(): Outcome<Unit>

    /** The bytes that the entries of all profiles use on the phone. */
    public suspend fun size(): Long
}
