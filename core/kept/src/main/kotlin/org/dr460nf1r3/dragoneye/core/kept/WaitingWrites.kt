package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The next write of each place. A place without one stays until its pause is over. */
internal class WaitingWrites {
    private val lock = Any()
    private val waiting = mutableMapOf<Place, Write?>()

    /** Puts what [next] makes of the write before it. True if the place had no pause. */
    fun put(
        place: Place,
        next: (before: Write?) -> Write,
    ): Boolean =
        synchronized(lock) {
            val isFirst = place !in waiting
            waiting[place] = next(waiting[place])
            isFirst
        }

    fun take(place: Place): Write? =
        synchronized(lock) { waiting[place].also { if (place in waiting) waiting[place] = null } }

    fun dropAll(which: (Place) -> Boolean = { true }) {
        synchronized(lock) { waiting.keys.filter(which).forEach { waiting[it] = null } }
    }

    /** An entry without work leaves the map, so its next value is written at once. */
    fun hasWork(place: Place): Boolean =
        synchronized(lock) { (waiting[place] != null).also { if (!it) waiting -= place } }

    fun places(): List<Place> = synchronized(lock) { waiting.keys.toList() }

    fun interface Write {
        suspend fun run()
    }

    data class Place(
        val profile: ProfileId,
        val kind: String,
        val id: String,
    ) {
        constructor(profile: Profile, kind: KeptKind<*>, id: String) : this(profile.id, kind.name, id)
    }
}
