package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import kotlin.time.Duration.Companion.minutes

private val PAUSE = 1.minutes

// The place of a task for all entries of a kind. No server gives an empty ID.
private const val ALL = ""

/**
 * Gives the answers of the servers to the [store] without a wait for the caller. An open screen can read every few
 * seconds, so an entry is written at once and then at most one time per minute, with its last value. The app must have
 * only one of it.
 */
public class KeptWriter(
    private val store: KeptStore,
    /** Lives as long as the process. */
    private val scope: CoroutineScope,
    /** False if the user does not want data for offline use. */
    private val isOn: suspend () -> Boolean = { true },
) : ProfileData {
    private val lock = Any()
    private val turn = Mutex()
    private val waiting = mutableMapOf<Place, Write?>()

    public fun <T> save(
        profile: Profile,
        entry: KeptEntry<T>,
    ) {
        put(profile, entry.kind, entry.id) { Write { store.write(profile, entry) } }
    }

    /** Changes the value that is in the store or on its way to it. The entry must have no title. */
    public fun <T> change(
        profile: Profile,
        kind: KeptKind<T>,
        id: String,
        change: (T) -> T,
    ) {
        put(profile, kind, id) { before ->
            Write {
                before?.run()
                store.read(profile, kind, id)?.let { last ->
                    store.write(profile, KeptEntry(kind, id, Dated(change(last.value), last.readAt)))
                }
            }
        }
    }

    public fun delete(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ) {
        put(profile, kind, id) { Write { store.delete(profile, kind, id) } }
    }

    /** Deletes the entries of the [kind] that are not in [ids]. */
    public fun retain(
        profile: Profile,
        kind: KeptKind<*>,
        ids: Set<String>,
    ) {
        put(profile, kind, ALL) {
            Write { store.headers(profile, kind).map { it.id }.forEach { if (it !in ids) delete(profile, kind, it) } }
        }
    }

    private fun put(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
        next: (before: Write?) -> Write,
    ) {
        val place = Place(profile = profile.id, kind = kind.name, id = id)
        val isFirst =
            synchronized(lock) {
                val isKnown = place in waiting
                waiting[place] = next(waiting[place])
                !isKnown
            }
        if (isFirst) scope.launch { writeAndPause(place) }
    }

    /** Writes what waits. Call it before Android can end the process. */
    public suspend fun flush() {
        synchronized(lock) { waiting.keys.toList() }.forEach { write(it) }
    }

    /** Deletes the entries of all profiles, also the ones that wait. */
    public suspend fun clear() {
        turn.withLock {
            synchronized(lock) { waiting.keys.forEach { waiting[it] = null } }
            store.deleteAll()
        }
    }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        turn.withLock {
            synchronized(lock) { waiting.keys.filter { it.profile == profile }.forEach { waiting[it] = null } }
        }
    }

    private suspend fun writeAndPause(place: Place) {
        while (hasWork(place)) {
            write(place)
            delay(PAUSE)
        }
    }

    // An entry without work leaves the map, so its next value is written at once.
    private fun hasWork(place: Place): Boolean =
        synchronized(lock) { (waiting[place] != null).also { if (!it) waiting -= place } }

    // The lock is over both steps, so an older value cannot replace a newer one.
    private suspend fun write(place: Place) {
        turn.withLock {
            val next = synchronized(lock) { waiting[place].also { if (place in waiting) waiting[place] = null } }
            if (next != null && isOn()) next.run()
        }
    }

    private fun interface Write {
        suspend fun run()
    }

    private data class Place(
        val profile: ProfileId,
        val kind: String,
        val id: String,
    )
}
