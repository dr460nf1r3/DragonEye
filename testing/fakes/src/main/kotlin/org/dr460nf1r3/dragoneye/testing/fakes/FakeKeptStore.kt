package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.toHeader
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The [owner] is null if nobody has a session, or if the profile has another Grafana now. */
class FakeKeptStore(
    private val owner: suspend (Profile) -> String? = { "dragon" },
) : KeptStore {
    private val entries = mutableMapOf<Place, Pair<KeptHeader, String>>()

    /** Each deletion of all entries fails with it while it is not null. */
    var deletionError: StackError? = null

    /** The IDs of all writes in their order. */
    val writes = mutableListOf<String>()

    override suspend fun ownerOf(profile: Profile): String? = owner(profile)

    override suspend fun <T> read(
        profile: Profile,
        kind: KeptKind<T>,
        id: String,
    ): Dated<T>? {
        val (header, text) = placeOf(profile, kind, id)?.let(entries::get) ?: return null
        return if (header.version == kind.version) Dated(kind.decode(text), header.readAt) else null
    }

    override suspend fun <T> write(
        profile: Profile,
        entry: KeptEntry<T>,
    ) {
        val place = placeOf(profile, entry.kind, entry.id) ?: return
        writes += entry.id
        entries[place] = entry.toHeader() to entry.kind.encode(entry.value.value)
    }

    override suspend fun headers(
        profile: Profile,
        kind: KeptKind<*>,
    ): List<KeptHeader> {
        val owner = ownerOf(profile)
        return entries
            .filterKeys { it.profile == profile.id && it.owner == owner && it.kind == kind.name }
            .map { (_, entry) -> entry.first }
            .filter { it.version == kind.version }
    }

    override suspend fun delete(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ) {
        placeOf(profile, kind, id)?.let(entries::remove)
    }

    override suspend fun deleteAll(profile: ProfileId): Outcome<Unit> =
        deletionError.orElse { entries.keys.removeAll { it.profile == profile } }

    override suspend fun deleteAll(): Outcome<Unit> = deletionError.orElse { entries.clear() }

    override suspend fun size(): Long = entries.values.sumOf { (_, text) -> text.length.toLong() }

    private suspend fun placeOf(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ): Place? {
        val owner = ownerOf(profile) ?: return null
        entries.keys.removeAll { it.profile == profile.id && it.owner != owner }
        return Place(profile = profile.id, owner = owner, kind = kind.name, id = id)
    }

    private data class Place(
        val profile: ProfileId,
        val owner: String,
        val kind: String,
        val id: String,
    )
}
