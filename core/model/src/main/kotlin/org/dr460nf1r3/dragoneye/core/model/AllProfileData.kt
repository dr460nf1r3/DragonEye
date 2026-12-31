package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * The one place that ends the time of a user in a profile and tells all stores of it. The app must have only one.
 * The parameters are functions, because a store can need the profiles, and a change of a profile needs the stores.
 */
public class AllProfileData(
    private val pending: () -> PendingEnds,
    private val stores: () -> Set<ProfileData>,
) {
    private val turn = Mutex()
    private val failed = MutableStateFlow(emptyMap<PendingEnd, Set<ProfileData>>())

    /** True while a store of this process could not delete what must go. No store shows this data any more. */
    public val dataLeft: Flow<Boolean> = failed.map { it.isNotEmpty() }.distinctUntilChanged()

    /**
     * Notes the [end], makes the [change] that ends the session or the profile, and then deletes the data. The result
     * is the one of the [change], and no store can prevent it.
     *
     * The deletion comes after the [change], because an answer on its way can still be saved until then. A [change]
     * that fails gets a second attempt, because the deletion can free the storage that it needs. [repeat] asks a store
     * that failed again.
     *
     * After a [change] to another address that fails, the profile still has the old one. The data stays, because it
     * belongs to this address.
     */
    public suspend fun <T> end(
        profile: ProfileId,
        end: ProfileEnd,
        change: suspend () -> Outcome<T>,
    ): Outcome<T> =
        withContext(NonCancellable) {
            turn.withLock {
                val record = PendingEnd(profile, end)
                val isOld = record in pending().ends.first()
                pending().add(record)
                val changed = change()
                if (changed is Outcome.Failure && end == ProfileEnd.MOVED) {
                    if (!isOld) pending().remove(record)
                    changed
                } else {
                    delete(record, stores())
                    if (changed is Outcome.Failure) change() else changed
                }
            }
        }

    /** Tries to complete each end that is still pending. */
    public suspend fun repeat() {
        withContext(NonCancellable) {
            turn.withLock { pending().ends.first().forEach { delete(it, failed.value[it] ?: stores()) } }
        }
    }

    // A store that fails does not keep the data of the other ones.
    private suspend fun delete(
        record: PendingEnd,
        asked: Set<ProfileData>,
    ) {
        val left = asked.filterTo(mutableSetOf()) { it.isLeft(record) }
        failed.update { if (left.isEmpty()) it - record else it + (record to left) }
        if (left.isEmpty()) pending().remove(record)
    }

    private suspend fun ProfileData.isLeft(record: PendingEnd): Boolean =
        try {
            forget(record.profile, record.end) is Outcome.Failure
        } catch (_: IOException) {
            true
        }
}
