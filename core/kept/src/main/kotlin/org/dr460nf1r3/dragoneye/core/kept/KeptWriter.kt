package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.kept.WaitingWrites.Place
import org.dr460nf1r3.dragoneye.core.kept.WaitingWrites.Write
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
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
 *
 * A write that waits belongs to the owner of its answer, so it never becomes an entry of the next one.
 */
public class KeptWriter(
    private val store: KeptStore,
    /** Lives as long as the process. */
    private val scope: CoroutineScope,
) : ProfileData {
    private val turn = Mutex()
    private val waiting = WaitingWrites()

    public suspend fun <T> save(
        profile: Profile,
        entry: KeptEntry<T>,
    ) {
        put(profile, entry.kind, entry.id) { Write { store.write(profile, entry) } }
    }

    /**
     * Writes what [next] makes of the value in the store. If this is null, the store gets the value that waited before,
     * or stays as it is.
     */
    public suspend fun <T> save(
        profile: Profile,
        kind: KeptKind<T>,
        id: String,
        next: (last: Dated<T>?) -> KeptEntry<T>?,
    ) {
        put(profile, kind, id) { before ->
            Write {
                val entry = next(store.read(profile, kind, id))
                if (entry == null) before?.run() else store.write(profile, entry)
            }
        }
    }

    /** Changes the value that is in the store or on its way to it. The entry must have no title. */
    public suspend fun <T> change(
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

    /** Does not wait for the turn of the entry, because the user can have no right to it any more. */
    public suspend fun delete(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ) {
        turn.withLock { drop(profile, kind, id) }
    }

    /**
     * Deletes the entries of the [kind] whose IDs are not in the [ids] of the [list] with the [listId]. This can wait,
     * so it uses the [list] of the time when it runs. An entry that is newer than the [list] stays, because the [list]
     * cannot know it.
     */
    public suspend fun <T> retain(
        profile: Profile,
        kind: KeptKind<*>,
        list: KeptKind<T>,
        listId: String,
        ids: (T) -> Set<String>,
    ) {
        put(profile, kind, ALL) {
            Write {
                waiting.take(Place(profile, list, listId))?.run()
                store.read(profile, list, listId)?.let { (value, readAt) ->
                    val known = ids(value)
                    store
                        .headers(profile, kind)
                        .filter { it.id !in known && it.readAt <= readAt }
                        .forEach { drop(profile, kind, it.id) }
                }
            }
        }
    }

    // Call it in the turn of the caller.
    private suspend fun drop(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
    ) {
        waiting.take(Place(profile, kind, id))
        store.delete(profile, kind, id)
    }

    private suspend fun put(
        profile: Profile,
        kind: KeptKind<*>,
        id: String,
        next: (before: Write?) -> Write,
    ) {
        val owner = store.ownerOf(profile) ?: return
        val place = Place(profile, kind, id)
        val isFirst =
            waiting.put(place) { before ->
                val write = next(before)
                Write { if (store.ownerOf(profile) == owner) write.run() }
            }
        if (isFirst) {
            scope.launch {
                while (waiting.hasWork(place)) {
                    write(place)
                    delay(PAUSE)
                }
            }
        }
    }

    /** Writes what waits. Call it before Android can end the process. */
    public suspend fun flush() {
        waiting.places().forEach { write(it) }
    }

    /** Deletes the entries of all profiles, also the ones that wait. */
    public suspend fun clear(): Outcome<Unit> =
        turn.withLock {
            waiting.dropAll()
            store.deleteAll()
        }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> {
        turn.withLock { waiting.dropAll { it.profile == profile } }
        return Outcome.Success(Unit)
    }

    // The lock is over both steps, so an older value cannot replace a newer one.
    private suspend fun write(place: Place) {
        turn.withLock {
            waiting.take(place)?.run()
        }
    }
}
